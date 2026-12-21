package vn.travelmate.application.service;

import java.util.List;
import vn.travelmate.application.port.in.CheckItineraryUseCase;
import vn.travelmate.domain.model.ItineraryCheck;
import vn.travelmate.domain.model.ItineraryCheck.Violation;
import vn.travelmate.domain.policy.ItineraryViolationPolicy;

public record CheckItineraryService(ItineraryViolationPolicy policy) implements CheckItineraryUseCase {
    @Override
    public List<Violation> check(ItineraryCheck input) {
        return policy.check(input);
    }
}
