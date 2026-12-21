package vn.travelmate.application.port.in;

import java.util.List;
import vn.travelmate.domain.model.ItineraryCheck.PlanDay;
import vn.travelmate.domain.model.ItineraryCheck.Violation;
import vn.travelmate.domain.model.SavedItinerary;

public interface SavedItineraryUseCase {
    SavedItinerary open(long tripId);

    Result check(long tripId, long revision, List<PlanDay> plan);

    Result save(long tripId, long revision, List<PlanDay> plan);

    record Result(long revision, List<Violation> violations) {}
}
