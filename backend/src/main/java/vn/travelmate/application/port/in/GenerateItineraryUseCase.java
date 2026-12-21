package vn.travelmate.application.port.in;

import java.util.List;
import vn.travelmate.domain.model.GeneratedItinerary;
import vn.travelmate.domain.model.ItineraryCheck;

public interface GenerateItineraryUseCase {
    GeneratedItinerary generate(ItineraryCheck rules, List<String> rankedAttractionIds);
}
