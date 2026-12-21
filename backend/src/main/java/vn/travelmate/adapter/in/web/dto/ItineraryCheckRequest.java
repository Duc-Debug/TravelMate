package vn.travelmate.adapter.in.web.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;

public record ItineraryCheckRequest(Fixture fixture, List<PlanDay> plan) {
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Fixture(Trip trip, List<Attraction> attractions, List<TravelLeg> travelLegs) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Trip(String startPointId, Long budgetVnd, List<TripDay> days) {}

    public record TripDay(LocalDate date, LocalTime start, LocalTime end, String startPointId) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Attraction(String id, Boolean active, Integer visitMinutes, Long feeVnd,
                             Map<LocalDate, List<List<LocalTime>>> openingWindowsByDate) {}

    public record TravelLeg(String from, String to, Integer minutes) {}

    public record PlanDay(LocalDate date, List<String> attractionIds, List<Visit> visits) {}

    public record Visit(String attractionId, LocalTime start) {}
}
