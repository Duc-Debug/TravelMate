package vn.travelmate.application.service;

import java.util.List;
import vn.travelmate.application.port.in.GenerateItineraryUseCase;
import vn.travelmate.domain.model.GeneratedItinerary;
import vn.travelmate.domain.model.ItineraryCheck;
import vn.travelmate.domain.policy.ItineraryInsertionPolicy;

public record GenerateItineraryService(ItineraryInsertionPolicy policy) implements GenerateItineraryUseCase {
    @Override
    public GeneratedItinerary generate(ItineraryCheck input, List<String> rankedIds) {
        return policy.generate(input, rankedIds);
    }
}
