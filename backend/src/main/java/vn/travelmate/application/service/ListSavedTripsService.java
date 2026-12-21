package vn.travelmate.application.service;

import java.util.List;
import java.util.Optional;
import vn.travelmate.application.port.in.CurrentSessionUseCase;
import vn.travelmate.application.port.in.ListSavedTripsUseCase;
import vn.travelmate.application.port.out.SavedTripStore;
import vn.travelmate.domain.model.SavedTrip;

public final class ListSavedTripsService implements ListSavedTripsUseCase {
    private final CurrentSessionUseCase sessions;
    private final SavedTripStore trips;

    public ListSavedTripsService(CurrentSessionUseCase sessions, SavedTripStore trips) {
        this.sessions = sessions;
        this.trips = trips;
    }

    @Override
    public Optional<List<SavedTrip>> listSavedTrips() {
        return sessions.currentSession().map(session -> trips.findByOwner(session.identity().email()));
    }
}
