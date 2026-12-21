package vn.travelmate.application.port.out;

import java.util.List;
import java.util.Optional;
import vn.travelmate.domain.model.SavedTrip;

public interface SavedTripStore {
    List<SavedTrip> findByOwner(String email);

    Optional<SavedTrip> findByOwnerAndId(String email, long id);

    Optional<SavedTrip> updateOwnedTrip(String email, SavedTrip trip);
}
