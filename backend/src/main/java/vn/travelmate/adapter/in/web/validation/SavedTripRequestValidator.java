package vn.travelmate.adapter.in.web.validation;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.regex.Pattern;
import vn.travelmate.adapter.in.web.exception.SessionApiException;

public final class SavedTripRequestValidator {
    private static final Pattern TRIP_DATE = Pattern.compile("[0-9]{4}-[0-9]{2}-[0-9]{2}");

    private SavedTripRequestValidator() {
    }

    public static LocalDate validateDate(String date) {
        if (date == null || !TRIP_DATE.matcher(date).matches()) {
            throw SessionApiException.invalidTripDate();
        }
        try {
            return LocalDate.parse(date);
        } catch (DateTimeParseException exception) {
            throw SessionApiException.invalidTripDate();
        }
    }
}
