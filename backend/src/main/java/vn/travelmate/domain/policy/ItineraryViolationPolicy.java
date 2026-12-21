package vn.travelmate.domain.policy;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import vn.travelmate.domain.model.ItineraryCheck;
import vn.travelmate.domain.model.ItineraryCheck.AttractionRules;
import vn.travelmate.domain.model.ItineraryCheck.Code;
import vn.travelmate.domain.model.ItineraryCheck.Leg;
import vn.travelmate.domain.model.ItineraryCheck.Location;
import vn.travelmate.domain.model.ItineraryCheck.PlanDay;
import vn.travelmate.domain.model.ItineraryCheck.Violation;
import vn.travelmate.domain.model.ItineraryCheck.Window;

public final class ItineraryViolationPolicy {
    public List<Violation> check(ItineraryCheck input) {
        Set<String> visited = new HashSet<>();
        List<Violation> violations = new ArrayList<>();
        long totalFee = 0;
        for (PlanDay day : input.plan()) {
            totalFee = Math.addExact(totalFee, checkDay(input, day, visited, violations));
        }
        if (totalFee > input.budgetVnd()) {
            violations.add(Violation.overBudget(totalFee - input.budgetVnd()));
        }
        return List.copyOf(violations);
    }

    private long checkDay(ItineraryCheck input, PlanDay day, Set<String> visited, List<Violation> violations) {
        var dayRules = input.days().get(day.date());
        Window dailyHours = dayRules.hours();
        List<Window> scheduledVisits = new ArrayList<>();
        String from = dayRules.startPointId();
        Integer previousEnd = dailyHours.start();
        boolean outsideDay = false;
        long totalFee = 0;

        for (int index = 0; index < day.visits().size(); index++) {
            var visit = day.visits().get(index);
            String attractionId = visit.attractionId();
            AttractionRules attraction = input.attractions().get(attractionId);
            Location location = new Location(day.date(), attractionId, index + 1);
            checkAttraction(attraction, visited.add(attractionId), location, violations);
            totalFee = Math.addExact(totalFee, attraction.feeVnd());

            Leg leg = new Leg(from, attractionId);
            Integer legMinutes = from.equals(attractionId) ? Integer.valueOf(0) : input.travelMinutes().get(leg);
            if (legMinutes == null) {
                violations.add(Violation.onLeg(Code.MISSING_TRAVEL_LEG, location, leg, null));
            }
            Integer arrival = previousEnd == null || legMinutes == null ? null : Math.addExact(previousEnd, legMinutes);
            List<Window> windows = attraction.openingWindows().getOrDefault(day.date(), List.of());
            Integer start = visit.start();
            if (start == null && arrival != null) {
                start = earliestOpenStart(windows, arrival, attraction.visitMinutes());
            }

            previousEnd = null;
            if (start != null) {
                Window scheduled = new Window(start, Math.addExact(start, attraction.visitMinutes()));
                checkTiming(scheduled, windows, scheduledVisits, location, leg, legMinutes, arrival, violations);
                outsideDay |= !dailyHours.contains(scheduled.start(), scheduled.end());
                scheduledVisits.add(scheduled);
                previousEnd = scheduled.end();
            } else {
                outsideDay |= checkUnknownArrival(dailyHours, windows, attraction.visitMinutes(), location, violations);
            }
            from = attractionId;
        }

        if (outsideDay) {
            violations.add(Violation.at(Code.DAY_LIMIT, new Location(day.date(), null, null)));
        }
        return totalFee;
    }

    private void checkAttraction(AttractionRules attraction, boolean firstVisit, Location location,
                                 List<Violation> violations) {
        if (!attraction.active()) violations.add(Violation.at(Code.INACTIVE_ATTRACTION, location));
        if (!firstVisit) violations.add(Violation.at(Code.DUPLICATE_VISIT, location));
    }

    private int earliestOpenStart(List<Window> windows, int arrival, int duration) {
        return windows.stream()
                .filter(window -> duration <= window.end() - Math.max(arrival, window.start()))
                .mapToInt(window -> Math.max(arrival, window.start()))
                .min().orElse(arrival);
    }

    private boolean checkUnknownArrival(Window dailyHours, List<Window> windows, int duration,
                                        Location location, List<Violation> violations) {
        boolean canFitOpening = windows.stream().anyMatch(window -> duration <= window.duration());
        if (!canFitOpening) violations.add(Violation.at(Code.OPENING_HOURS, location));
        return duration > dailyHours.duration()
                || (canFitOpening && windows.stream().noneMatch(window -> duration <= window.minutesWithin(dailyHours)));
    }

    private void checkTiming(Window scheduled, List<Window> windows, List<Window> previousVisits,
                             Location location, Leg leg, Integer legMinutes, Integer arrival,
                             List<Violation> violations) {
        if (previousVisits.stream().anyMatch(scheduled::overlaps)) {
            violations.add(Violation.at(Code.OVERLAPPING_VISITS, location));
        }
        if (arrival != null && scheduled.start() < arrival && (location.visit() > 1 || legMinutes > 0)) {
            violations.add(Violation.onLeg(Code.INSUFFICIENT_TRAVEL_TIME, location, leg, arrival - scheduled.start()));
        }
        if (windows.stream().noneMatch(window -> window.contains(scheduled.start(), scheduled.end()))) {
            violations.add(Violation.at(Code.OPENING_HOURS, location));
        }
    }
}
