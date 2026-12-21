package vn.travelmate.application.port.in;

import vn.travelmate.domain.model.SavedTrip;

public interface ManageTripUseCase {
    SavedTrip read(long id);

    SavedTrip rename(long id, String title);
}
