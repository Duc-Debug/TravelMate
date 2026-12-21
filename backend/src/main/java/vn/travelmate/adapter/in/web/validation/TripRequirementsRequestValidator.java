package vn.travelmate.adapter.in.web.validation;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Pattern;
import vn.travelmate.adapter.in.web.dto.TripRequirementsRequest;
import vn.travelmate.domain.exception.InvalidTripRequirements;
import vn.travelmate.domain.model.TripRequirements;
import vn.travelmate.domain.model.TripRequirements.Day;

public final class TripRequirementsRequestValidator {
    private static final Pattern DATE = Pattern.compile("[0-9]{4}-[0-9]{2}-[0-9]{2}");
    private static final Pattern TIME = Pattern.compile("[0-9]{2}:[0-9]{2}");

    private TripRequirementsRequestValidator() {
    }

    public static TripRequirements validate(TripRequirementsRequest request) {
        var errors = new LinkedHashMap<String, String>();
        var start = date(request.startDate(), "startDate", errors);
        var end = date(request.endDate(), "endDate", errors);
        var days = new ArrayList<Day>();
        if (request.days() != null) {
            for (int index = 0; index < request.days().size(); index++) {
                var day = request.days().get(index);
                String path = "days[" + index + "].";
                days.add(day == null ? null : new Day(date(day.date(), path + "date", errors),
                        day.departurePointId(), time(day.startTime(), path + "startTime", errors),
                        time(day.endTime(), path + "endTime", errors)));
            }
        }
        var interests = new LinkedHashMap<String, Integer>();
        if (request.interests() != null) {
            request.interests().forEach((id, value) -> {
                try {
                    interests.put(id, value == null ? null : value.intValueExact());
                } catch (ArithmeticException exception) {
                    errors.put("interests." + id, "Chọn trọng số nguyên từ 1 đến 5.");
                    interests.put(id, null);
                }
            });
        }
        Long budget = null;
        if (request.budgetVnd() != null) {
            try {
                budget = request.budgetVnd().longValueExact();
            } catch (ArithmeticException exception) {
                errors.put("budgetVnd", "Nhập ngân sách bằng số nguyên VND.");
            }
        }
        try {
            return new TripRequirements(request.cityId(), start, end, days, interests, budget);
        } catch (InvalidTripRequirements exception) {
            exception.fields().forEach(errors::putIfAbsent);
            throw new InvalidTripRequirements(errors);
        }
    }

    private static LocalDate date(String value, String field, Map<String, String> errors) {
        if (value == null || value.isBlank()) {
            return null;
        }
        if (DATE.matcher(value).matches()) {
            try {
                return LocalDate.parse(value);
            } catch (DateTimeParseException exception) {
                errors.put(field, "Nhập ngày hợp lệ theo định dạng YYYY-MM-DD.");
                return null;
            }
        }
        errors.put(field, "Nhập ngày hợp lệ theo định dạng YYYY-MM-DD.");
        return null;
    }

    private static LocalTime time(String value, String field, Map<String, String> errors) {
        if (value == null || value.isBlank()) {
            return null;
        }
        if (TIME.matcher(value).matches()) {
            try {
                return LocalTime.parse(value);
            } catch (DateTimeParseException exception) {
                errors.put(field, "Nhập giờ địa phương hợp lệ theo định dạng HH:mm.");
                return null;
            }
        }
        errors.put(field, "Nhập giờ địa phương hợp lệ theo định dạng HH:mm.");
        return null;
    }
}
