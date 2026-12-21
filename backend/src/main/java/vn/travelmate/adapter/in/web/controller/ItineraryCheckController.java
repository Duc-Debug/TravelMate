package vn.travelmate.adapter.in.web.controller;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.time.LocalDate;
import java.util.List;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import vn.travelmate.adapter.in.web.dto.ItineraryCheckRequest;
import vn.travelmate.adapter.in.web.validation.ItineraryCheckRequestValidator;
import vn.travelmate.application.port.in.CheckItineraryUseCase;
import vn.travelmate.domain.exception.DomainException;
import vn.travelmate.domain.model.ItineraryCheck.Violation;

@RestController
public class ItineraryCheckController {
    private final CheckItineraryUseCase checkItinerary;
    private final ItineraryCheckRequestValidator validator = new ItineraryCheckRequestValidator();

    public ItineraryCheckController(CheckItineraryUseCase checkItinerary) {
        this.checkItinerary = checkItinerary;
    }

    @PostMapping(path = "/api/itineraries/check", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Result> check(@RequestBody ItineraryCheckRequest request) {
        var input = validator.validate(request);
        List<ViolationResponse> errors;
        try {
            errors = checkItinerary.check(input).stream().map(ViolationResponse::from).toList();
        } catch (ArithmeticException error) {
            throw new DomainException("INVALID_INPUT", "Dữ liệu kiểm tra lịch không hợp lệ.");
        }
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(new Result(errors));
    }

    public record Result(List<ViolationResponse> violations) {}

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record ViolationResponse(String code, LocalDate date, String attractionId, Integer visit, String from,
                                    String to, Integer minutesShort, Long amountOverVnd) {
        private static ViolationResponse from(Violation violation) {
            var location = violation.location();
            var leg = violation.leg();
            return new ViolationResponse(violation.code().name(), location == null ? null : location.date(),
                    location == null ? null : location.attractionId(), location == null ? null : location.visit(),
                    leg == null ? null : leg.from(), leg == null ? null : leg.to(),
                    violation.minutesShort(), violation.amountOverVnd());
        }
    }
}
