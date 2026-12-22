package vn.travelmate.application.port.out;

import java.util.List;
import java.util.Optional;
import vn.travelmate.domain.model.ItineraryCheck.PlanDay;
import vn.travelmate.domain.model.SavedItinerary.Rules;
import vn.travelmate.domain.model.SavedTripRequirements;
import vn.travelmate.domain.model.SavedTripRequirements.Summary;
import vn.travelmate.domain.model.TripRequirements;

public interface TripRequirementsStore {
    Optional<Long> create(String ownerEmail, TripRequirements requirements);

    Optional<Long> create(String ownerEmail, TripRequirements requirements, Rules rules);

    boolean update(String ownerEmail, SavedTripRequirements current, TripRequirements requirements,
                   Rules rules, List<PlanDay> plan, String summary);

    List<Summary> findAllOwnedBy(String ownerEmail);

    Optional<SavedTripRequirements> findOwnedBy(String ownerEmail, long id);

    Optional<SavedTripRequirements> findByItinerary(String ownerEmail, long itineraryId);
}
