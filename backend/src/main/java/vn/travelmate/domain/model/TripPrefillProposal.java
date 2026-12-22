package vn.travelmate.domain.model;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;

public record TripPrefillProposal(String cityId, LocalDate startDate, LocalDate endDate, Long budgetVnd,
                                  List<Day> days, List<Interest> interests, Map<String, String> issues) {
    public TripPrefillProposal {
        days = List.copyOf(days);
        interests = List.copyOf(interests);
        issues = Map.copyOf(issues);
    }

    public record Day(LocalDate date, String departurePointId, LocalTime startTime, LocalTime endTime) {}

    public record Interest(String id, Integer weight) {}
}
