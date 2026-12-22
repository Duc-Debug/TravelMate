package vn.travelmate.domain.model;

import java.util.List;

public record ExtractedTripRequirements(String cityId, String startDate, String endDate, String budgetVnd,
                                     List<ExtractedDay> days, List<ExtractedInterest> interests) {
    public record ExtractedDay(String date, String departurePointId, String startTime, String endTime) {}

    public record ExtractedInterest(String id, Integer weight) {}
}
