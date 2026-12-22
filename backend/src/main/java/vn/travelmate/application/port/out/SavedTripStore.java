package vn.travelmate.application.port.out;

import java.util.List;
import java.util.Optional;
import vn.travelmate.domain.model.ItineraryCheck.PlanDay;
import vn.travelmate.domain.model.SavedItinerary;
import vn.travelmate.domain.model.SavedTrip;

public interface SavedTripStore {
    List<SavedTrip> findByOwner(String email);

    Optional<SavedTrip> findByOwnerAndId(String email, long id);

    Optional<SavedTrip> updateOwnedTrip(String email, SavedTrip trip);

    Optional<SavedItinerary> findItinerary(String email, long tripId);

    boolean updateItinerary(String email, long tripId, long revision, List<PlanDay> plan, String summary);

    boolean confirmItinerary(String email, long tripId, long revision);
}
