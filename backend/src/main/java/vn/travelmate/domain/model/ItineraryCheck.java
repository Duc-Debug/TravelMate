package vn.travelmate.domain.model;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

public record ItineraryCheck(
        long budgetVnd, Map<LocalDate, DayRules> days,
        Map<String, AttractionRules> attractions, Map<Leg, Integer> travelMinutes, List<PlanDay> plan
) {
    public record Window(int start, int end) {
        public int duration() {
            return end - start;
        }

        public int minutesWithin(Window other) {
            return Math.max(0, Math.min(end, other.end) - Math.max(start, other.start));
        }

        public boolean contains(int visitStart, int visitEnd) {
            return visitStart >= start && visitEnd <= end;
        }

        public boolean overlaps(Window other) {
            return start < other.end && end > other.start;
        }
    }

    public record DayRules(String startPointId, Window hours) {}

    public record AttractionRules(boolean active, int visitMinutes, long feeVnd,
                                  Map<LocalDate, List<Window>> openingWindows) {}

    public record Leg(String from, String to) {}

    public record PlanDay(LocalDate date, List<Visit> visits) {}

    public record Visit(String attractionId, Integer start) {}

    public record Location(LocalDate date, String attractionId, Integer visit) {}

    public record Violation(Code code, Location location, Leg leg, Integer minutesShort, Long amountOverVnd) {
        public static Violation at(Code code, Location location) {
            return new Violation(code, location, null, null, null);
        }

        public static Violation onLeg(Code code, Location location, Leg leg, Integer minutesShort) {
            return new Violation(code, location, leg, minutesShort, null);
        }

        public static Violation overBudget(long amount) {
            return new Violation(Code.BUDGET, null, null, null, amount);
        }
    }

    public enum Code {
        INACTIVE_ATTRACTION, DUPLICATE_VISIT, MISSING_TRAVEL_LEG, OVERLAPPING_VISITS,
        INSUFFICIENT_TRAVEL_TIME, OPENING_HOURS, DAY_LIMIT, BUDGET
    }
}
