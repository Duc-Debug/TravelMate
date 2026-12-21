package vn.travelmate.application.service;

import vn.travelmate.application.exception.AccessException;
import vn.travelmate.application.exception.AccessException.Reason;
import vn.travelmate.application.port.in.CurrentSessionUseCase;
import vn.travelmate.application.port.in.ManageSavedTripUseCase;
import vn.travelmate.application.port.out.SavedTripStore;
import vn.travelmate.domain.model.SavedTrip;

public final class ManageSavedTripService implements ManageSavedTripUseCase {
    private final CurrentSessionUseCase sessions;
    private final SavedTripStore trips;

    public ManageSavedTripService(CurrentSessionUseCase sessions, SavedTripStore trips) {
        this.sessions = sessions;
        this.trips = trips;
    }

    @Override
    public SavedTrip get(long id) {
        return trips.findByOwnerAndId(sessionEmail(), id)
                .orElseThrow(() -> new AccessException(Reason.NOT_FOUND));
    }

    @Override
    public SavedTrip update(long id, UpdateTrip update) {
        String email = sessionEmail();
        var trip = new SavedTrip(id, update.title(), update.date(), update.itinerary(), false);
        return trips.updateOwnedTrip(email, trip)
                .orElseThrow(() -> new AccessException(Reason.NOT_FOUND));
    }

    private String sessionEmail() {
        return sessions.currentSession()
                .orElseThrow(() -> new AccessException(Reason.SIGN_IN_REQUIRED))
                .identity().email();
    }
}
