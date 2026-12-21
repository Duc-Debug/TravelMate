package vn.travelmate.adapter.in.web.dto;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

public record TripRequirementsRequest(String cityId, String startDate, String endDate, List<DayRequest> days,
                                      Map<String, BigDecimal> interests, BigDecimal budgetVnd) {
    public record DayRequest(String date, String departurePointId, String startTime, String endTime) {
    }
}
