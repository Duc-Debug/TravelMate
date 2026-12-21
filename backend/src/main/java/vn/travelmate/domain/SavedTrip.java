package vn.travelmate.domain;

import java.time.LocalDate;

public record SavedTrip(long id, String title, LocalDate date, String itinerary) {
}
