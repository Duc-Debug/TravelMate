package vn.travelmate.application.port.in;

import java.util.List;
import vn.travelmate.domain.model.ItineraryCheck.Violation;
import vn.travelmate.domain.model.SavedTripRequirements;
import vn.travelmate.domain.model.SavedTripRequirements.Summary;
import vn.travelmate.domain.model.TripPlanningOptions;
import vn.travelmate.domain.model.TripRequirements;

public interface TripRequirementsUseCase {
    TripPlanningOptions options();

    long create(TripRequirements requirements);

    List<Summary> list();

    SavedTripRequirements get(long id);

    UpdateResult update(long id, Long revision, TripRequirements requirements, boolean allowVisitRemoval);

    record UpdateResult(SavedTripRequirements trip, List<Violation> violations) {}
}
