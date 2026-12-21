package vn.travelmate.application.service;

import java.util.List;
import vn.travelmate.application.port.in.GenerateItineraryUseCase;
import vn.travelmate.domain.model.GeneratedItinerary;
import vn.travelmate.domain.model.ItineraryCheck;
import vn.travelmate.domain.policy.ItineraryPlannerStrategy;

public final class GenerateItineraryService implements GenerateItineraryUseCase {
    private final ItineraryPlannerStrategy plannerStrategy;

    public GenerateItineraryService(ItineraryPlannerStrategy plannerStrategy) {
        this.plannerStrategy = plannerStrategy;
    }

    @Override
    public GeneratedItinerary generate(ItineraryCheck rules, List<String> rankedAttractionIds) {
        return plannerStrategy.generate(rules, rankedAttractionIds);
    }
}
