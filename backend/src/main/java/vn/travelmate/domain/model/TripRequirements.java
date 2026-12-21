package vn.travelmate.domain.model;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import vn.travelmate.domain.exception.InvalidTripRequirements;

public record TripRequirements(
        String cityId,
        LocalDate startDate,
        LocalDate endDate,
        List<Day> days,
        Map<String, Integer> interests,
        Long budgetVnd
) {
    public TripRequirements {
        var errors = new LinkedHashMap<String, String>();
        if (cityId == null || cityId.isBlank()) {
            errors.put("cityId", "Chọn điểm đến.");
        }
        int daysToValidate = validateDates(startDate, endDate, days, errors);
        for (int index = 0; index < daysToValidate; index++) {
            validateDay(days.get(index), startDate, index, errors);
        }
        validateInterests(interests, errors);
        if (budgetVnd == null || budgetVnd < 0) {
            errors.put("budgetVnd", "Nhập ngân sách từ 0 đồng trở lên.");
        }
        if (!errors.isEmpty()) {
            throw new InvalidTripRequirements(errors);
        }
        days = List.copyOf(days);
        interests = Map.copyOf(interests);
    }

    public record Day(LocalDate date, String departurePointId, LocalTime startTime, LocalTime endTime) {
    }

    private static int validateDates(LocalDate startDate, LocalDate endDate, List<Day> days,
                                     Map<String, String> errors) {
        if (startDate == null) {
            errors.put("startDate", "Chọn ngày bắt đầu.");
        }
        if (endDate == null) {
            errors.put("endDate", "Chọn ngày kết thúc.");
        } else if (startDate != null && endDate.isBefore(startDate)) {
            errors.put("endDate", "Ngày kết thúc phải từ ngày bắt đầu trở đi.");
        }
        if (days == null || days.isEmpty()) {
            errors.put("days", "Nhập khung giờ cho từng ngày của chuyến đi.");
            return 0;
        }
        if (startDate != null && endDate != null && !endDate.isBefore(startDate)
                && ChronoUnit.DAYS.between(startDate, endDate) + 1 != days.size()) {
            errors.put("days", "Nhập đủ một khung giờ cho mỗi ngày của chuyến đi.");
        }
        return days.size();
    }

    private static void validateDay(Day day, LocalDate startDate, int index, Map<String, String> errors) {
        String field = "days[" + index + "]";
        if (day == null) {
            errors.put(field, "Nhập thông tin ngày đi.");
            return;
        }
        if (day.date() == null || (startDate != null && ChronoUnit.DAYS.between(startDate, day.date()) != index)) {
            errors.put(field + ".date", "Ngày đi phải khớp với khoảng ngày của chuyến.");
        }
        if (day.departurePointId() == null || day.departurePointId().isBlank()) {
            errors.put(field + ".departurePointId", "Chọn điểm xuất phát.");
        }
        if (day.startTime() == null) {
            errors.put(field + ".startTime", "Nhập giờ bắt đầu.");
        }
        if (day.endTime() == null) {
            errors.put(field + ".endTime", "Nhập giờ kết thúc.");
        } else if (day.startTime() != null && !day.endTime().isAfter(day.startTime())) {
            errors.put(field + ".endTime", "Giờ kết thúc phải sau giờ bắt đầu.");
        }
    }

    private static void validateInterests(Map<String, Integer> interests, Map<String, String> errors) {
        if (interests == null || interests.isEmpty()) {
            errors.put("interests", "Chọn ít nhất một nhóm sở thích.");
            return;
        }
        interests.forEach((id, weight) -> {
            if (id == null || id.isBlank()) {
                errors.put("interests", "Nhóm sở thích không hợp lệ.");
            } else if (weight == null || weight < 1 || weight > 5) {
                errors.put("interests." + id, "Chọn trọng số từ 1 đến 5.");
            }
        });
    }
}
