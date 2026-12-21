package vn.travelmate.adapter.in.web.controller;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import vn.travelmate.adapter.in.web.dto.ItineraryCheckRequest;
import vn.travelmate.adapter.in.web.validation.ItineraryCheckRequestValidator;
import vn.travelmate.application.port.in.GenerateItineraryUseCase;
import vn.travelmate.application.port.in.GenerateSavedItineraryUseCase;
import vn.travelmate.domain.exception.DomainException;
import vn.travelmate.domain.model.GeneratedItinerary;
import vn.travelmate.domain.model.ItineraryCheck.DayRules;
import vn.travelmate.adapter.in.web.controller.ItineraryCheckController.ViolationResponse;

@RestController
public class ItineraryGenerationController {
    private final GenerateItineraryUseCase generator;
    private final GenerateSavedItineraryUseCase savedGenerator;
    private final ItineraryCheckRequestValidator validator = new ItineraryCheckRequestValidator();

    public ItineraryGenerationController(GenerateItineraryUseCase generator, GenerateSavedItineraryUseCase savedGenerator) {
        this.generator = generator;
        this.savedGenerator = savedGenerator;
    }

    @PostMapping(path = "/api/itineraries/generate", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Result> generate(@RequestBody GenerateRequest request) {
        var input = validator.validate(new ItineraryCheckRequest(request.fixture(), List.of()));
        var rankedIds = request.rankedAttractionIds();
        if (rankedIds == null || rankedIds.stream().anyMatch(id -> id == null || !input.attractions().containsKey(id))) {
            throw new DomainException("INVALID_INPUT", "Danh sách điểm xếp hạng không hợp lệ.");
        }
        var result = generator.generate(input, rankedIds);
        return response(Result.from(result, input.days(), Map.of(), input.budgetVnd(), null));
    }

    @PostMapping("/api/trip-requirements/{id}/itinerary/generate")
    public ResponseEntity<Result> generateSaved(@PathVariable("id") long id) {
        var result = savedGenerator.generate(id);
        return response(Result.from(result.itinerary(), result.days(), result.names(), result.budgetVnd(), result.cityName()));
    }

    private static ResponseEntity<Result> response(Result result) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(result);
    }

    public record GenerateRequest(ItineraryCheckRequest.Fixture fixture, List<String> rankedAttractionIds) {}

    public record Result(List<DayResponse> days, long totalFeeVnd, long budgetVnd, boolean feasible,
                         boolean canConfirm, List<ViolationResponse> violations, Map<String, String> names, String cityName) {
        static Result from(GeneratedItinerary itinerary, Map<LocalDate, DayRules> rules, Map<String, String> names,
                           long budgetVnd, String cityName) {
            var days = itinerary.days().stream().map(day -> DayResponse.from(day, rules.get(day.date()))).toList();
            return new Result(days, itinerary.totalFeeVnd(), budgetVnd, itinerary.feasible(), itinerary.feasible(),
                    itinerary.violations().stream().map(ViolationResponse::from).toList(), names, cityName);
        }
    }

    public record DayResponse(LocalDate date, String startPointId, String start, String end, List<VisitResponse> visits) {
        static DayResponse from(GeneratedItinerary.Day day, DayRules rules) {
            return new DayResponse(day.date(), rules.startPointId(), clock(rules.hours().start()), clock(rules.hours().end()),
                    day.visits().stream().map(VisitResponse::from).toList());
        }
    }

    public record VisitResponse(String attractionId, String from, String start, String end, int travelMinutes,
                                int waitingMinutes, long feeVnd) {
        static VisitResponse from(GeneratedItinerary.ScheduledVisit visit) {
            return new VisitResponse(visit.attractionId(), visit.from(), clock(visit.start()), clock(visit.end()),
                    visit.travelMinutes(), visit.waitingMinutes(), visit.feeVnd());
        }
    }

    private static String clock(int minutes) {
        return LocalTime.of(minutes / 60, minutes % 60).toString();
    }
}
