package vn.travelmate.domain.model;

import java.time.LocalDate;
import java.util.List;
import vn.travelmate.domain.model.ItineraryCheck.Violation;

public record GeneratedItinerary(
        List<GeneratedDay> days,
        boolean feasible,
        boolean empty,
        long totalCostVnd,
        int totalTravelMinutes,
        int totalWaitingMinutes,
        int totalVisitMinutes,
        List<Violation> violations
) {
    public boolean canConfirm() {
        return feasible && !empty && violations.isEmpty();
    }

    public record GeneratedDay(
            LocalDate date,
            List<ScheduledVisit> visits,
            int travelMinutes,
            int waitingMinutes,
            int visitMinutes,
            long costVnd,
            String emptyReason
    ) {}

    public record ScheduledVisit(
            int order,
            String attractionId,
            int start,
            int end,
            long feeVnd,
            int legMinutes,
            int waitMinutes
    ) {}
}
