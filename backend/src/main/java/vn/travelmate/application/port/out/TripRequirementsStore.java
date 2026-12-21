package vn.travelmate.application.port.out;

import java.util.List;
import java.util.Optional;
import vn.travelmate.domain.model.SavedTripRequirements;
import vn.travelmate.domain.model.SavedTripRequirements.Summary;
import vn.travelmate.domain.model.TripRequirements;

public interface TripRequirementsStore {
    Optional<Long> create(String ownerEmail, TripRequirements requirements);

    List<Summary> findAllOwnedBy(String ownerEmail);

    Optional<SavedTripRequirements> findOwnedBy(String ownerEmail, long id);
}
