package vn.travelmate.domain.model;

import java.time.LocalDate;
import java.util.List;
import vn.travelmate.domain.model.ItineraryCheck.PlanDay;
import vn.travelmate.domain.model.ItineraryCheck.Violation;
import vn.travelmate.domain.model.ItineraryCheck.Visit;

public record GeneratedItinerary(List<Day> days, long totalFeeVnd, List<Violation> violations) {
    public GeneratedItinerary {
        days = List.copyOf(days);
        violations = List.copyOf(violations);
    }

    public boolean feasible() {
        return violations.isEmpty() && days.stream().anyMatch(day -> !day.visits().isEmpty());
    }

    public List<PlanDay> plan() {
        return days.stream().map(Day::plan).toList();
    }

    public record Day(LocalDate date, List<ScheduledVisit> visits) {
        public Day {
            visits = List.copyOf(visits);
        }

        public int travelMinutes() {
            return visits.stream().mapToInt(ScheduledVisit::travelMinutes).sum();
        }

        public PlanDay plan() {
            return new PlanDay(date, visits.stream().map(visit -> new Visit(visit.attractionId(), visit.start())).toList());
        }
    }

    public record ScheduledVisit(String attractionId, String from, int start, int end,
                                 int travelMinutes, int waitingMinutes, long feeVnd) {}
}
