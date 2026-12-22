package vn.travelmate.domain.model;

import java.time.LocalDate;
import java.util.Map;

public record SavedTripRequirements(long id, String cityName, TripRequirements requirements,
                                    Map<String, String> departurePointNames, Long itineraryId, Long itineraryRevision) {
    public SavedTripRequirements {
        departurePointNames = Map.copyOf(departurePointNames);
    }

    public record Summary(long id, String cityName, LocalDate startDate, LocalDate endDate, long budgetVnd) {
    }
}
