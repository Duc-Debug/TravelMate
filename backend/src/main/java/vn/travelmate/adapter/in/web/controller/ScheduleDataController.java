package vn.travelmate.adapter.in.web.controller;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import vn.travelmate.adapter.in.web.exception.SessionApiException;
import vn.travelmate.adapter.in.web.validation.WriteRequestValidator;
import vn.travelmate.application.port.in.ManageScheduleDataUseCase.CityTravelLegs;
import vn.travelmate.application.port.in.ManageScheduleDataUseCase;
import vn.travelmate.domain.model.DayOpeningSchedule;
import vn.travelmate.domain.model.OpeningWindow;
import vn.travelmate.domain.model.StartPoint;
import vn.travelmate.domain.model.TravelLeg.FromKind;
import vn.travelmate.domain.model.TravelLeg;

@RestController
@RequestMapping("/api")
public class ScheduleDataController {
    private final ManageScheduleDataUseCase scheduleData;

    public ScheduleDataController(ManageScheduleDataUseCase scheduleData) {
        this.scheduleData = scheduleData;
    }

    public record ClosureRequest(LocalDate date, Boolean closed) {}

    @GetMapping("/attractions/{id}/closures")
    public ResponseEntity<List<LocalDate>> closures(@PathVariable String id) {
        return ok(scheduleData.closures(id));
    }

    @PutMapping(path = "/attractions/{id}/closures", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<List<LocalDate>> setClosure(
            @RequestHeader(name = WriteRequestValidator.HEADER, required = false) String header,
            @PathVariable String id, @RequestBody ClosureRequest request) {
        WriteRequestValidator.requireHeader(header);
        if (request == null || request.date() == null || request.closed() == null) {
            throw SessionApiException.invalidField("date", "Hãy chọn ngày và trạng thái đóng cửa.");
        }
        scheduleData.setClosure(id, request.date(), request.closed());
        return closures(id);
    }

    @GetMapping("/attractions/{id}/opening-hours")
    public ResponseEntity<List<DayScheduleResponse>> openingHours(@PathVariable String id) {
        return ok(scheduleData.openingHours(id).stream().map(DayScheduleResponse::from).toList());
    }

    @PutMapping(path = "/attractions/{id}/opening-hours", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<List<DayScheduleResponse>> saveOpeningHours(
            @RequestHeader(name = WriteRequestValidator.HEADER, required = false) String header,
            @PathVariable String id,
            @RequestBody OpeningHoursRequest request) {
        WriteRequestValidator.requireHeader(header);
        if (request == null || request.days() == null) {
            throw SessionApiException.invalidField("days", "Hãy gửi danh sách ngày trong tuần.");
        }
        List<DayOpeningSchedule> schedules = request.days().stream().map(this::toSchedule).toList();
        return ok(scheduleData.saveOpeningHours(id, schedules).stream().map(DayScheduleResponse::from).toList());
    }

    @GetMapping("/cities/{cityId}/start-points")
    public ResponseEntity<List<StartPointResponse>> startPoints(@PathVariable String cityId) {
        return ok(scheduleData.startPoints(cityId).stream().map(StartPointResponse::from).toList());
    }

    @PostMapping(path = "/cities/{cityId}/start-points", consumes = MediaType.APPLICATION_JSON_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public StartPointResponse createStartPoint(
            @RequestHeader(name = WriteRequestValidator.HEADER, required = false) String header,
            @PathVariable String cityId,
            @RequestBody StartPointRequest request) {
        WriteRequestValidator.requireHeader(header);
        if (request == null) {
            throw SessionApiException.invalidField("name", "Hãy nhập tên điểm xuất phát.");
        }
        return StartPointResponse.from(scheduleData.saveStartPoint(cityId, null, request.name()));
    }

    @GetMapping("/cities/{cityId}/travel-legs")
    public ResponseEntity<TravelLegsResponse> travelLegs(@PathVariable String cityId) {
        return ok(TravelLegsResponse.from(scheduleData.travelLegs(cityId)));
    }

    @PutMapping(path = "/cities/{cityId}/travel-legs", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<TravelLegsResponse> saveTravelLegs(
            @RequestHeader(name = WriteRequestValidator.HEADER, required = false) String header,
            @PathVariable String cityId,
            @RequestBody TravelLegsRequest request) {
        WriteRequestValidator.requireHeader(header);
        if (request == null || request.legs() == null) {
            throw SessionApiException.invalidField("legs", "Hãy gửi danh sách chặng di chuyển.");
        }
        List<TravelLeg> legs = request.legs().stream().map(item -> toLeg(cityId, item)).toList();
        return ok(TravelLegsResponse.from(scheduleData.saveTravelLegs(cityId, legs)));
    }

    private DayOpeningSchedule toSchedule(DayScheduleRequest item) {
        if (item == null || item.dayOfWeek() == null) {
            throw SessionApiException.invalidField("days", "Ngày trong tuần không hợp lệ.");
        }
        DayOfWeek day;
        try {
            day = DayOfWeek.valueOf(item.dayOfWeek().strip().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw SessionApiException.invalidField("days", "Ngày trong tuần không hợp lệ.");
        }
        List<OpeningWindow> windows = item.windows() == null ? List.of()
                : item.windows().stream().map(this::toWindow).toList();
        return new DayOpeningSchedule(day, Boolean.TRUE.equals(item.closed()), windows);
    }

    private OpeningWindow toWindow(WindowRequest window) {
        if (window == null || window.openTime() == null || window.closeTime() == null) {
            throw SessionApiException.invalidField("windows", "Hãy nhập đủ giờ mở và giờ đóng.");
        }
        try {
            return new OpeningWindow(LocalTime.parse(window.openTime()), LocalTime.parse(window.closeTime()));
        } catch (RuntimeException e) {
            if (e instanceof vn.travelmate.domain.exception.DomainException domainException) {
                throw domainException;
            }
            throw SessionApiException.invalidField("windows", "Định dạng giờ phải là HH:mm.");
        }
    }

    private TravelLeg toLeg(String cityId, TravelLegInput input) {
        if (input == null || input.fromKind() == null || input.minutes() == null) {
            throw SessionApiException.invalidField("legs", "Chặng di chuyển thiếu thông tin bắt buộc.");
        }
        FromKind fromKind;
        try {
            fromKind = FromKind.valueOf(input.fromKind().strip().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw SessionApiException.invalidField("legs", "Loại điểm đi không hợp lệ.");
        }
        int minutes;
        try {
            minutes = input.minutes().intValueExact();
        } catch (ArithmeticException e) {
            throw SessionApiException.invalidField("minutes", "Số phút di chuyển phải là số nguyên.");
        }
        return new TravelLeg(cityId, fromKind, input.fromId(), input.toAttractionId(), minutes);
    }

    private static <T> ResponseEntity<T> ok(T body) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(body);
    }

    public record OpeningHoursRequest(List<DayScheduleRequest> days) {
    }

    public record DayScheduleRequest(String dayOfWeek, Boolean closed, List<WindowRequest> windows) {
    }

    public record WindowRequest(String openTime, String closeTime) {
    }

    public record WindowResponse(String openTime, String closeTime) {
        static WindowResponse from(OpeningWindow window) {
            return new WindowResponse(window.openTime().toString(), window.closeTime().toString());
        }
    }

    public record DayScheduleResponse(String dayOfWeek, boolean closed, List<WindowResponse> windows) {
        static DayScheduleResponse from(DayOpeningSchedule schedule) {
            return new DayScheduleResponse(schedule.dayOfWeek().name(), schedule.closed(),
                    schedule.windows().stream().map(WindowResponse::from).toList());
        }
    }

    public record StartPointRequest(String name) {
    }

    public record StartPointResponse(String id, String cityId, String name) {
        static StartPointResponse from(StartPoint point) {
            return new StartPointResponse(point.id(), point.cityId(), point.name());
        }
    }

    public record TravelLegInput(String fromKind, String fromId, String toAttractionId, BigDecimal minutes) {
    }

    public record TravelLegsRequest(List<TravelLegInput> legs) {
    }

    public record TravelLegResponse(String fromKind, String fromId, String toAttractionId, int minutes) {
        static TravelLegResponse from(TravelLeg leg) {
            return new TravelLegResponse(leg.fromKind().name(), leg.fromId(), leg.toAttractionId(), leg.minutes());
        }
    }

    public record MissingLegResponse(String fromKind, String fromId, String toAttractionId) {
        static MissingLegResponse from(ManageScheduleDataUseCase.MissingTravelLeg leg) {
            return new MissingLegResponse(leg.fromKind().name(), leg.fromId(), leg.toAttractionId());
        }
    }

    public record AttractionRefResponse(String id, String name) {
    }

    public record TravelLegsResponse(
            List<StartPointResponse> startPoints,
            List<AttractionRefResponse> attractions,
            List<TravelLegResponse> legs,
            List<MissingLegResponse> missingLegs
    ) {
        static TravelLegsResponse from(CityTravelLegs data) {
            return new TravelLegsResponse(
                    data.startPoints().stream().map(StartPointResponse::from).toList(),
                    data.attractions().stream().map(a -> new AttractionRefResponse(a.id(), a.name())).toList(),
                    data.legs().stream().map(TravelLegResponse::from).toList(),
                    data.missingLegs().stream().map(MissingLegResponse::from).toList()
            );
        }
    }
}
