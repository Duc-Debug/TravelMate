package vn.travelmate.domain.model;

import java.time.LocalDate;
import vn.travelmate.domain.validation.DomainGuards;

public record SavedTrip(long id, String title, LocalDate date, String itinerary, boolean editable, Status status) {
    public enum Status {
        DRAFT, CONFIRMED, SUMMARY
    }

    public SavedTrip {
        title = DomainGuards.requireNonBlank(title, "INVALID_TRIP_TITLE", "Tiêu đề chuyến đi không được để trống.");
        date = DomainGuards.requireNonNull(date, "INVALID_TRIP_DATE", "Ngày chuyến đi không được để trống.");
        itinerary = DomainGuards.requireNonBlank(itinerary, "INVALID_TRIP_ITINERARY", "Lịch trình không được để trống.");
        status = status == null ? (editable ? Status.DRAFT : Status.SUMMARY) : status;
    }

    public SavedTrip(long id, String title, LocalDate date, String itinerary, boolean editable) {
        this(id, title, date, itinerary, editable, editable ? Status.DRAFT : Status.SUMMARY);
    }
}
