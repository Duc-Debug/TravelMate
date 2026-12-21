package vn.travelmate.application.port.out;

import java.util.List;
import vn.travelmate.domain.model.SavedTrip;

public interface SavedTripStore {
    List<SavedTrip> findByOwner(String email);
}
