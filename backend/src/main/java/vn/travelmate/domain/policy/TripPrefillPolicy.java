package vn.travelmate.domain.policy;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.time.temporal.ChronoUnit;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;
import vn.travelmate.domain.model.ExtractedTripRequirements;
import vn.travelmate.domain.model.TripPlanningOptions;
import vn.travelmate.domain.model.TripPlanningOptions.Selection;
import vn.travelmate.domain.model.TripPrefillProposal;
import vn.travelmate.domain.model.TripPrefillProposal.Day;
import vn.travelmate.domain.model.TripPrefillProposal.Interest;

public final class TripPrefillPolicy {
    private static final DateTimeFormatter VIETNAMESE_DATE = DateTimeFormatter.ofPattern("d/M/uuuu")
            .withResolverStyle(ResolverStyle.STRICT);
    private static final Pattern AMOUNT = Pattern.compile("^(\\d+(?:[.,]\\d+)?)\\s*(nghìn|ngàn|k|triệu|tr|tỷ)?$");
    private static final long MAX_SAFE_VND = 9_007_199_254_740_991L;

    public TripPrefillProposal normalize(ExtractedTripRequirements raw, TripPlanningOptions options) {
        var issues = new LinkedHashMap<String, String>();
        var cityId = selection(raw.cityId(), options.cities().stream().map(city -> new Selection(city.id(), city.name())).toList());
        var city = options.cities().stream().filter(item -> item.id().equals(cityId)).findFirst().orElse(null);
        if (cityId == null) issues.put("cityId", "Chưa xác định thành phố đang hoạt động.");
        LocalDate start = date(raw.startDate());
        LocalDate end = date(raw.endDate());
        if (start == null) issues.put("startDate", "Chưa xác định ngày bắt đầu.");
        if (end == null || (start != null && end.isBefore(start))) {
            end = null;
            issues.put("endDate", "Chưa xác định ngày kết thúc hợp lệ.");
        }
        Long budget = budget(raw.budgetVnd());
        if (budget == null) issues.put("budgetVnd", "Chưa xác định ngân sách VND không âm.");
        var days = days(raw.days(), start, end, city == null ? List.of() : city.departurePoints(), issues);
        var interests = interests(raw.interests(), options.interests(), issues);
        return new TripPrefillProposal(cityId, start, end, budget, days, interests, issues);
    }

    private static List<Day> days(List<ExtractedTripRequirements.ExtractedDay> extracted, LocalDate start,
                                  LocalDate end, List<Selection> points, Map<String, String> issues) {
        var result = new LinkedHashMap<LocalDate, Day>();
        var duplicates = new HashSet<LocalDate>();
        for (var raw : extracted == null ? List.<ExtractedTripRequirements.ExtractedDay>of() : extracted) {
            LocalDate date = date(raw.date());
            if (date == null || start == null || date.isBefore(start) || date.isAfter(end == null ? start : end)) {
                issues.put("days", "Kiểm tra ngày và khung giờ từng ngày.");
                continue;
            }
            if (duplicates.contains(date) || result.containsKey(date)) {
                duplicates.add(date);
                result.remove(date);
                issues.put("days." + date, "Có nhiều đề xuất cho cùng ngày, cần nhập lại.");
                continue;
            }
            String point = selection(raw.departurePointId(), points);
            LocalTime from = time(raw.startTime());
            LocalTime to = time(raw.endTime());
            String field = "days." + date;
            if (point == null) issues.put(field + ".departurePointId", "Chưa xác định điểm xuất phát thuộc thành phố.");
            if (from == null) issues.put(field + ".startTime", "Chưa xác định giờ bắt đầu.");
            if (to == null || (from != null && !to.isAfter(from))) {
                to = null;
                issues.put(field + ".endTime", "Chưa xác định giờ kết thúc hợp lệ.");
            }
            result.put(date, new Day(date, point, from, to));
        }
        if (start == null || end == null || result.size() != ChronoUnit.DAYS.between(start, end) + 1) {
            issues.putIfAbsent("days", "Cần bổ sung điểm xuất phát và khung giờ cho từng ngày.");
        }
        return result.values().stream().sorted(java.util.Comparator.comparing(Day::date)).toList();
    }

    private static List<Interest> interests(List<ExtractedTripRequirements.ExtractedInterest> extracted,
                                            List<Selection> options, Map<String, String> issues) {
        var weights = new LinkedHashMap<String, Integer>();
        for (var raw : extracted == null ? List.<ExtractedTripRequirements.ExtractedInterest>of() : extracted) {
            String id = selection(raw.id(), options);
            if (id == null) {
                issues.put("interests", "Có nhóm sở thích chưa xác định trong danh mục.");
                continue;
            }
            Integer weight = raw.weight();
            if (weight != null && (weight < 1 || weight > 5)) weight = null;
            if (weights.containsKey(id) && !java.util.Objects.equals(weights.get(id), weight)) weight = null;
            weights.put(id, weight);
            if (weight == null) issues.put("interests." + id, "Chọn trọng số từ 1 đến 5.");
        }
        if (weights.isEmpty()) issues.putIfAbsent("interests", "Chưa xác định nhóm sở thích.");
        return weights.entrySet().stream().map(entry -> new Interest(entry.getKey(), entry.getValue())).toList();
    }

    private static String selection(String value, List<Selection> options) {
        if (value == null || value.isBlank()) return null;
        String normalized = value.strip();
        var exactId = options.stream().filter(item -> item.id().equals(normalized)).findFirst();
        if (exactId.isPresent()) return exactId.orElseThrow().id();
        var matches = options.stream().filter(item -> item.name().equalsIgnoreCase(normalized)).toList();
        return matches.size() == 1 ? matches.getFirst().id() : null;
    }

    private static LocalDate date(String text) {
        if (text == null) return null;
        try {
            LocalDate date = text.contains("/") ? LocalDate.parse(text.strip(), VIETNAMESE_DATE) : LocalDate.parse(text.strip());
            return date.getYear() >= 1 && date.getYear() <= 9999 ? date : null;
        } catch (DateTimeParseException exception) {
            return null;
        }
    }

    private static LocalTime time(String text) {
        if (text == null) return null;
        try {
            var value = LocalTime.parse(text.strip());
            return value.getSecond() == 0 && value.getNano() == 0 ? value : null;
        } catch (DateTimeParseException exception) {
            return null;
        }
    }

    private static Long budget(String text) {
        if (text == null) return null;
        String value = text.strip().toLowerCase(Locale.ROOT).replaceFirst("\\s*(vnd|đồng|đ|₫)$", "").strip();
        if (value.matches("\\d{1,3}(?:\\.\\d{3})+")) value = value.replace(".", "");
        var match = AMOUNT.matcher(value);
        if (!match.matches()) return null;
        try {
            String unit = match.group(2);
            String number = match.group(1);
            if (unit == null && !number.matches("\\d+")) return null;
            long multiplier = switch (unit == null ? "" : unit) {
                case "nghìn", "ngàn", "k" -> 1000;
                case "triệu", "tr" -> 1_000_000;
                case "tỷ" -> 1_000_000_000;
                default -> 1;
            };
            long amount = new BigDecimal(number.replace(',', '.')).multiply(BigDecimal.valueOf(multiplier)).longValueExact();
            return amount <= MAX_SAFE_VND ? amount : null;
        } catch (ArithmeticException | NumberFormatException exception) {
            return null;
        }
    }
}
