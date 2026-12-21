package vn.travelmate.adapter.in.web.validation;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import vn.travelmate.adapter.in.web.dto.ItineraryCheckRequest;
import vn.travelmate.domain.exception.DomainException;
import vn.travelmate.domain.model.ItineraryCheck;
import vn.travelmate.domain.model.ItineraryCheck.AttractionRules;
import vn.travelmate.domain.model.ItineraryCheck.DayRules;
import vn.travelmate.domain.model.ItineraryCheck.Leg;
import vn.travelmate.domain.model.ItineraryCheck.PlanDay;
import vn.travelmate.domain.model.ItineraryCheck.Visit;
import vn.travelmate.domain.model.ItineraryCheck.Window;

public final class ItineraryCheckRequestValidator {
    public ItineraryCheck validate(ItineraryCheckRequest request) {
        var fixture = required(request.fixture());
        var trip = required(fixture.trip());
        String defaultOrigin = trip.startPointId() == null ? null : identifier(trip.startPointId());
        long budget = nonnegative(trip.budgetVnd());
        Map<LocalDate, DayRules> days = new HashMap<>();
        Set<String> origins = new HashSet<>();
        if (defaultOrigin != null) origins.add(defaultOrigin);
        for (var day : required(trip.days())) {
            LocalDate date = required(required(day).date());
            String origin = identifier(day.startPointId() == null ? defaultOrigin : day.startPointId());
            putOnce(days, date, new DayRules(origin, window(day.start(), day.end())));
            origins.add(origin);
        }
        require(!days.isEmpty());

        Map<String, AttractionRules> attractions = new HashMap<>();
        for (var attraction : required(fixture.attractions())) {
            String id = identifier(required(attraction).id());
            require(!origins.contains(id));
            int duration = required(attraction.visitMinutes());
            require(duration > 0);
            Map<LocalDate, List<Window>> openings = new HashMap<>();
            required(attraction.openingWindowsByDate()).forEach((date, values) -> {
                require(date != null);
                openings.put(date, openingWindows(values));
            });
            putOnce(attractions, id, new AttractionRules(required(attraction.active()), duration,
                    nonnegative(attraction.feeVnd()), Map.copyOf(openings)));
        }

        Map<Leg, Integer> travelMinutes = new HashMap<>();
        for (var leg : required(fixture.travelLegs())) {
            String from = identifier(required(leg).from());
            String to = identifier(leg.to());
            require((origins.contains(from) || attractions.containsKey(from)) && attractions.containsKey(to));
            int minutes = required(leg.minutes());
            require(minutes >= 0);
            putOnce(travelMinutes, new Leg(from, to), minutes);
        }

        Set<LocalDate> plannedDates = new HashSet<>();
        List<PlanDay> plan = required(request.plan()).stream().map(day -> {
            LocalDate date = required(required(day).date());
            require(days.containsKey(date) && plannedDates.add(date));
            return new PlanDay(date, visits(day, attractions));
        }).sorted(Comparator.comparing(PlanDay::date)).toList();
        return new ItineraryCheck(budget, Map.copyOf(days), Map.copyOf(attractions),
                Map.copyOf(travelMinutes), plan);
    }

    private List<Visit> visits(ItineraryCheckRequest.PlanDay day, Map<String, AttractionRules> attractions) {
        require((day.visits() == null) != (day.attractionIds() == null));
        if (day.visits() != null) {
            return day.visits().stream().map(visit -> {
                String id = knownAttraction(required(visit).attractionId(), attractions);
                return new Visit(id, visit.start() == null ? null : minutes(visit.start()));
            }).toList();
        }
        return day.attractionIds().stream().map(id -> new Visit(knownAttraction(id, attractions), null)).toList();
    }

    private String knownAttraction(String id, Map<String, AttractionRules> attractions) {
        require(attractions.containsKey(identifier(id)));
        return id;
    }

    private List<Window> openingWindows(List<List<LocalTime>> values) {
        var sorted = required(values).stream().map(this::openingWindow)
                .sorted(Comparator.comparingInt(Window::start)).toList();
        for (int i = 1; i < sorted.size(); i++) {
            require(!sorted.get(i - 1).overlaps(sorted.get(i)));
        }
        return sorted;
    }

    private Window openingWindow(List<LocalTime> times) {
        require(required(times).size() == 2);
        return window(times.get(0), times.get(1));
    }

    private Window window(LocalTime start, LocalTime end) {
        int startMinutes = minutes(start);
        int endMinutes = minutes(end);
        require(startMinutes < endMinutes);
        return new Window(startMinutes, endMinutes);
    }

    private int minutes(LocalTime value) {
        LocalTime time = required(value);
        require(time.getSecond() == 0 && time.getNano() == 0);
        return time.toSecondOfDay() / 60;
    }

    private String identifier(String value) {
        require(!required(value).isBlank());
        return value;
    }

    private long nonnegative(Long value) {
        require(required(value) >= 0);
        return value;
    }

    private <K, V> void putOnce(Map<K, V> map, K key, V value) {
        require(map.putIfAbsent(key, value) == null);
    }

    private <T> T required(T value) {
        require(value != null);
        return value;
    }

    private void require(boolean valid) {
        if (!valid) throw new DomainException("INVALID_INPUT", "Dữ liệu kiểm tra lịch không hợp lệ.");
    }
}
