package vn.travelmate.application.port.in;

import java.util.List;
import vn.travelmate.domain.model.GeneratedItinerary;
import vn.travelmate.domain.model.ItineraryCheck.PlanDay;
import vn.travelmate.domain.model.ItineraryCheck.Violation;
import vn.travelmate.domain.model.SavedItinerary;

public interface SavedItineraryUseCase {
    SavedItinerary open(long tripId);

    Result check(long tripId, long revision, List<PlanDay> plan);

    Result save(long tripId, long revision, List<PlanDay> plan);

    GeneratedItinerary preview(long tripId, long revision);

    Result replace(long tripId, long revision, List<PlanDay> plan);

    Result confirm(long tripId, long revision);

    record Result(long revision, SavedItinerary.Status status, List<Violation> violations) {}
}
