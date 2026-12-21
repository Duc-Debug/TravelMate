package vn.travelmate.application.port.out;

import java.util.List;
import vn.travelmate.domain.SavedTrip;

public interface SavedTripStore {
    List<SavedTrip> findByOwner(String email);
}
