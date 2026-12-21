package vn.travelmate.application.port.in;

import java.util.List;
import java.util.Optional;
import vn.travelmate.domain.model.SavedTrip;

public interface ListSavedTripsUseCase {
    Optional<List<SavedTrip>> listSavedTrips();
}
