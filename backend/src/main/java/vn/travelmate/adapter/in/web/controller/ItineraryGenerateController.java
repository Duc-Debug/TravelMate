package vn.travelmate.adapter.in.web.controller;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import vn.travelmate.adapter.in.web.controller.ItineraryCheckController.ViolationResponse;
import vn.travelmate.adapter.in.web.dto.ItineraryGenerateRequest;
import vn.travelmate.adapter.in.web.validation.ItineraryGenerateRequestValidator;
import vn.travelmate.application.port.in.GenerateItineraryUseCase;
import vn.travelmate.domain.exception.DomainException;
import vn.travelmate.domain.model.GeneratedItinerary;
import vn.travelmate.domain.model.GeneratedItinerary.GeneratedDay;
import vn.travelmate.domain.model.GeneratedItinerary.ScheduledVisit;

@RestController
public class ItineraryGenerateController {
    private final GenerateItineraryUseCase generateItinerary;
    private final ItineraryGenerateRequestValidator validator = new ItineraryGenerateRequestValidator();

    public ItineraryGenerateController(GenerateItineraryUseCase generateItinerary) {
        this.generateItinerary = generateItinerary;
    }

    @PostMapping(path = "/api/itineraries/generate", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Result> generate(@RequestBody ItineraryGenerateRequest request) {
        var input = validator.validate(request);
        GeneratedItinerary generated;
        try {
            generated = generateItinerary.generate(input.rules(), input.rankedAttractionIds());
        } catch (ArithmeticException error) {
            throw new DomainException("INVALID_INPUT", "Dữ liệu sinh lịch không hợp lệ.");
        }
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(Result.from(generated));
    }

    @ExceptionHandler(DomainException.class)
    ResponseEntity<ErrorResult> handleDomainError(DomainException exception) {
        return ResponseEntity.badRequest()
                .cacheControl(CacheControl.noStore())
                .body(new ErrorResult(HttpStatus.BAD_REQUEST.value(), exception.code(), exception.getMessage(), Map.of()));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    ResponseEntity<ErrorResult> handleMalformedRequest() {
        return ResponseEntity.badRequest()
                .cacheControl(CacheControl.noStore())
                .body(new ErrorResult(HttpStatus.BAD_REQUEST.value(), "INVALID_INPUT", "Nội dung yêu cầu không hợp lệ.", Map.of()));
    }

    public record ErrorResult(int status, String code, String message, Map<String, String> fields) {}

    public record Result(
            List<DayResult> days,
            boolean feasible,
            boolean empty,
            boolean canConfirm,
            long totalCostVnd,
            int totalTravelMinutes,
            int totalWaitingMinutes,
            int totalVisitMinutes,
            List<ViolationResponse> violations
    ) {
        private static Result from(GeneratedItinerary itinerary) {
            return new Result(
                    itinerary.days().stream().map(DayResult::from).toList(),
                    itinerary.feasible(),
                    itinerary.empty(),
                    itinerary.canConfirm(),
                    itinerary.totalCostVnd(),
                    itinerary.totalTravelMinutes(),
                    itinerary.totalWaitingMinutes(),
                    itinerary.totalVisitMinutes(),
                    itinerary.violations().stream().map(ViolationResponse::from).toList()
            );
        }
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record DayResult(
            LocalDate date,
            List<VisitResult> visits,
            int travelMinutes,
            int waitingMinutes,
            int visitMinutes,
            long costVnd,
            String emptyReason
    ) {
        private static DayResult from(GeneratedDay day) {
            return new DayResult(
                    day.date(),
                    day.visits().stream().map(VisitResult::from).toList(),
                    day.travelMinutes(),
                    day.waitingMinutes(),
                    day.visitMinutes(),
                    day.costVnd(),
                    day.emptyReason()
            );
        }
    }

    public record VisitResult(
            int order,
            String attractionId,
            LocalTime start,
            LocalTime end,
            long feeVnd,
            int legMinutes,
            int waitMinutes
    ) {
        private static VisitResult from(ScheduledVisit visit) {
            return new VisitResult(
                    visit.order(),
                    visit.attractionId(),
                    LocalTime.ofSecondOfDay(visit.start() * 60L),
                    LocalTime.ofSecondOfDay(visit.end() * 60L),
                    visit.feeVnd(),
                    visit.legMinutes(),
                    visit.waitMinutes()
            );
        }
    }
}
