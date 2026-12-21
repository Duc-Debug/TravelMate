package vn.travelmate.application.port.in;

import java.util.Map;
import vn.travelmate.domain.model.GeneratedItinerary;
import vn.travelmate.domain.model.ItineraryCheck.DayRules;
import java.time.LocalDate;

public interface GenerateSavedItineraryUseCase {
    Result generate(long tripId);

    record Result(GeneratedItinerary itinerary, Map<LocalDate, DayRules> days, Map<String, String> names,
                  long budgetVnd, String cityName) {}
}
