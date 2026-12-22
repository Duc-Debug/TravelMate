package vn.travelmate.adapter.in.web.controller;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import vn.travelmate.adapter.in.web.controller.ItineraryCheckController.ViolationResponse;
import vn.travelmate.adapter.in.web.validation.WriteRequestValidator;
import vn.travelmate.application.port.in.SavedItineraryUseCase;
import vn.travelmate.domain.exception.DomainException;
import vn.travelmate.domain.model.ItineraryCheck.PlanDay;
import vn.travelmate.domain.model.ItineraryCheck.Visit;
import vn.travelmate.domain.model.SavedItinerary.Place;

@RestController
@RequestMapping("/api/trips/{tripId}/itinerary")
public class SavedItineraryController {
    private final SavedItineraryUseCase itineraries;

    public SavedItineraryController(SavedItineraryUseCase itineraries) {
        this.itineraries = itineraries;
    }

    @GetMapping
    public ResponseEntity<ItineraryResponse> open(@PathVariable long tripId) {
        var trip = itineraries.open(tripId);
        var days = trip.rules().days().entrySet().stream().sorted(Map.Entry.comparingByKey())
                .map(entry -> new DayResponse(entry.getKey(), time(entry.getValue().hours().start()),
                        time(entry.getValue().hours().end()), entry.getValue().startPointId()))
                .toList();
        var plan = trip.plan().stream().map(day -> new PlanResponse(day.date(),
                day.visits().stream().map(visit -> new VisitResponse(visit.attractionId(),
                        time(visit.start()))).toList())).toList();
        return uncached(new ItineraryResponse(trip.tripId(), trip.title(), trip.revision(), trip.status().name(),
                trip.rules().budgetVnd(), days,
                trip.rules().attractions().stream().map(AttractionResponse::from).toList(),
                trip.rules().travelLegs().stream().map(leg -> new TravelLegResponse(leg.from(), leg.to(), leg.minutes())).toList(),
                plan));
    }

    @PostMapping(path = "/check", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<CheckResponse> check(@PathVariable long tripId, @RequestBody EditRequest request) {
        List<PlanDay> plan = readPlan(request);
        return result(itineraries.check(tripId, request.revision(), plan));
    }

    @PutMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<CheckResponse> save(@PathVariable long tripId,
            @RequestHeader(name = WriteRequestValidator.HEADER, required = false) String marker,
            @RequestBody EditRequest request) {
        WriteRequestValidator.requireHeader(marker);
        List<PlanDay> plan = readPlan(request);
        return result(itineraries.save(tripId, request.revision(), plan));
    }

    @PostMapping(path = "/preview", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ItineraryGenerateController.Result> preview(@PathVariable long tripId,
            @RequestBody ConfirmRequest request) {
        return uncached(ItineraryGenerateController.Result.from(itineraries.preview(tripId, readRevision(request))));
    }

    @PutMapping(path = "/replace", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<CheckResponse> replace(@PathVariable long tripId,
            @RequestHeader(name = WriteRequestValidator.HEADER, required = false) String marker,
            @RequestBody EditRequest request) {
        WriteRequestValidator.requireHeader(marker);
        List<PlanDay> plan = readPlan(request);
        return result(itineraries.replace(tripId, request.revision(), plan));
    }

    @PostMapping(path = "/confirm", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<CheckResponse> confirm(@PathVariable long tripId,
            @RequestHeader(name = WriteRequestValidator.HEADER, required = false) String marker,
            @RequestBody ConfirmRequest request) {
        WriteRequestValidator.requireHeader(marker);
        return result(itineraries.confirm(tripId, readRevision(request)));
    }

    private static long readRevision(ConfirmRequest request) {
        if (request == null || request.revision() == null || request.revision() < 0) {
            throw invalidInput();
        }
        return request.revision();
    }

    private ResponseEntity<CheckResponse> result(SavedItineraryUseCase.Result result) {
        return uncached(new CheckResponse(result.revision(), result.status().name(),
                result.violations().stream().map(ViolationResponse::from).toList()));
    }

    private List<PlanDay> readPlan(EditRequest request) {
        if (request == null || request.revision() == null || request.revision() < 0 || request.plan() == null) {
            throw invalidInput();
        }
        return request.plan().stream().map(day -> {
            if (day == null || day.date() == null || day.visits() == null) throw invalidInput();
            return new PlanDay(day.date(), day.visits().stream().map(visit -> {
                if (visit == null || visit.attractionId() == null || visit.attractionId().isBlank()
                        || visit.start() == null || visit.start().getSecond() != 0 || visit.start().getNano() != 0) {
                    throw invalidInput();
                }
                return new Visit(visit.attractionId(), visit.start().toSecondOfDay() / 60);
            }).toList());
        }).toList();
    }

    private static DomainException invalidInput() {
        return new DomainException("INVALID_INPUT", "Dữ liệu lịch trình không hợp lệ.");
    }

    private static <T> ResponseEntity<T> uncached(T body) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(body);
    }

    private static String time(int minutes) {
        return LocalTime.ofSecondOfDay(minutes * 60L).toString();
    }

    public record EditRequest(Long revision, List<EditableDay> plan) {}

    public record ConfirmRequest(Long revision) {}

    public record EditableDay(LocalDate date, List<EditableVisit> visits) {}

    public record EditableVisit(String attractionId, LocalTime start) {}

    public record DayResponse(LocalDate date, String start, String end, String startPointId) {}

    public record TravelLegResponse(String from, String to, int minutes) {}

    public record PlanResponse(LocalDate date, List<VisitResponse> visits) {}

    public record VisitResponse(String attractionId, String start) {}

    public record AttractionResponse(String id, String name, boolean active, int visitMinutes, long feeVnd,
                                     Map<LocalDate, List<List<String>>> openingWindowsByDate) {
        static AttractionResponse from(Place attraction) {
            var rules = attraction.rules();
            var windows = rules.openingWindows().entrySet().stream().collect(Collectors.toMap(
                    Map.Entry::getKey, entry -> entry.getValue().stream()
                            .map(window -> List.of(time(window.start()), time(window.end()))).toList()));
            return new AttractionResponse(attraction.id(), attraction.name(), rules.active(),
                    rules.visitMinutes(), rules.feeVnd(), windows);
        }
    }

    public record ItineraryResponse(long tripId, String title, long revision, String status, long budgetVnd,
                                    List<DayResponse> days, List<AttractionResponse> attractions,
                                    List<TravelLegResponse> travelLegs, List<PlanResponse> plan) {}

    public record CheckResponse(long revision, String status, List<ViolationResponse> violations) {}
}
