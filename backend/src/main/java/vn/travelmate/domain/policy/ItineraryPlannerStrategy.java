package vn.travelmate.domain.policy;

import java.util.List;
import vn.travelmate.domain.model.GeneratedItinerary;
import vn.travelmate.domain.model.ItineraryCheck;

public interface ItineraryPlannerStrategy {
    GeneratedItinerary generate(ItineraryCheck rules, List<String> rankedAttractionIds);
}
