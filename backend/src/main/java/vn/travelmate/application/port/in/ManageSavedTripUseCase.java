package vn.travelmate.application.port.in;

import java.time.LocalDate;
import vn.travelmate.domain.model.SavedTrip;

public interface ManageSavedTripUseCase {
    SavedTrip get(long id);

    SavedTrip update(long id, UpdateTrip update);

    record UpdateTrip(String title, LocalDate date, String itinerary) {
    }
}
