package vn.travelmate.domain.policy;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import vn.travelmate.domain.model.GeneratedItinerary;
import vn.travelmate.domain.model.GeneratedItinerary.GeneratedDay;
import vn.travelmate.domain.model.GeneratedItinerary.ScheduledVisit;
import vn.travelmate.domain.model.ItineraryCheck;
import vn.travelmate.domain.model.ItineraryCheck.AttractionRules;
import vn.travelmate.domain.model.ItineraryCheck.DayRules;
import vn.travelmate.domain.model.ItineraryCheck.Leg;
import vn.travelmate.domain.model.ItineraryCheck.PlanDay;
import vn.travelmate.domain.model.ItineraryCheck.Violation;
import vn.travelmate.domain.model.ItineraryCheck.Visit;
import vn.travelmate.domain.model.ItineraryCheck.Window;

public final class InsertionPlannerStrategy implements ItineraryPlannerStrategy {
    private final ItineraryViolationPolicy violationPolicy;

    public InsertionPlannerStrategy(ItineraryViolationPolicy violationPolicy) {
        this.violationPolicy = violationPolicy;
    }

    @Override
    public GeneratedItinerary generate(ItineraryCheck rules, List<String> rankedAttractionIds) {
        List<LocalDate> sortedDates = rules.days().keySet().stream().sorted().toList();
        Map<LocalDate, List<String>> planByDate = new HashMap<>();
        for (LocalDate date : sortedDates) {
            planByDate.put(date, new ArrayList<>());
        }

        Set<String> selected = new HashSet<>();
        for (String attractionId : rankedAttractionIds) {
            AttractionRules attraction = rules.attractions().get(attractionId);
            if (attraction == null || !attraction.active() || selected.contains(attractionId)) {
                continue;
            }
            InsertionCandidate best = findBestInsertion(rules, sortedDates, planByDate, attractionId);
            if (best != null) {
                planByDate.get(sortedDates.get(best.dayIndex())).add(best.insertPosition(), attractionId);
                selected.add(attractionId);
            }
        }

        return buildResult(rules, sortedDates, planByDate);
    }

    private InsertionCandidate findBestInsertion(
            ItineraryCheck rules,
            List<LocalDate> sortedDates,
            Map<LocalDate, List<String>> planByDate,
            String attractionId
    ) {
        InsertionCandidate best = null;
        for (int dayIndex = 0; dayIndex < sortedDates.size(); dayIndex++) {
            LocalDate date = sortedDates.get(dayIndex);
            List<String> existing = planByDate.get(date);
            int currentTravel = computeDayTravel(rules, date, existing);

            for (int pos = 0; pos <= existing.size(); pos++) {
                List<String> candidateDayIds = new ArrayList<>(existing);
                candidateDayIds.add(pos, attractionId);

                List<ScheduledVisit> scheduled = scheduleDayVisits(rules, date, candidateDayIds);
                if (scheduled == null) {
                    continue;
                }

                ItineraryCheck candidateCheck = toCheckInput(rules, sortedDates, planByDate, date, candidateDayIds);
                if (!violationPolicy.check(candidateCheck).isEmpty()) {
                    continue;
                }

                int newTravel = scheduled.stream().mapToInt(ScheduledVisit::legMinutes).sum();
                int travelDelta = newTravel - currentTravel;
                int insertedStart = scheduled.get(pos).start();
                InsertionCandidate candidate = new InsertionCandidate(travelDelta, dayIndex, insertedStart, pos);
                if (best == null || candidate.isBetterThan(best)) {
                    best = candidate;
                }
            }
        }
        return best;
    }

    private ItineraryCheck toCheckInput(
            ItineraryCheck rules,
            List<LocalDate> sortedDates,
            Map<LocalDate, List<String>> planByDate,
            LocalDate overrideDate,
            List<String> overrideIds
    ) {
        List<PlanDay> planDays = new ArrayList<>(sortedDates.size());
        for (LocalDate date : sortedDates) {
            List<String> ids = date.equals(overrideDate) ? overrideIds : planByDate.get(date);
            List<Visit> visits = ids.stream().map(id -> new Visit(id, null)).toList();
            planDays.add(new PlanDay(date, visits));
        }
        return new ItineraryCheck(rules.budgetVnd(), rules.days(), rules.attractions(), rules.travelMinutes(), planDays);
    }

    private int computeDayTravel(ItineraryCheck rules, LocalDate date, List<String> attractionIds) {
        if (attractionIds.isEmpty()) {
            return 0;
        }
        List<ScheduledVisit> scheduled = scheduleDayVisits(rules, date, attractionIds);
        return scheduled == null ? 0 : scheduled.stream().mapToInt(ScheduledVisit::legMinutes).sum();
    }

    private List<ScheduledVisit> scheduleDayVisits(ItineraryCheck rules, LocalDate date, List<String> attractionIds) {
        DayRules dayRules = rules.days().get(date);
        String from = dayRules.startPointId();
        int previousEnd = dayRules.hours().start();
        List<ScheduledVisit> visits = new ArrayList<>(attractionIds.size());

        for (int index = 0; index < attractionIds.size(); index++) {
            String attractionId = attractionIds.get(index);
            AttractionRules attraction = rules.attractions().get(attractionId);
            Integer legMinutes = from.equals(attractionId)
                    ? Integer.valueOf(0)
                    : rules.travelMinutes().get(new Leg(from, attractionId));
            if (legMinutes == null) {
                return null;
            }
            int arrival = Math.addExact(previousEnd, legMinutes);
            List<Window> windows = attraction.openingWindows().getOrDefault(date, List.of());
            Integer start = earliestOpenStart(windows, arrival, attraction.visitMinutes());
            if (start == null) {
                return null;
            }
            int end = Math.addExact(start, attraction.visitMinutes());
            if (!dayRules.hours().contains(start, end)) {
                return null;
            }
            int waitMinutes = start - arrival;
            visits.add(new ScheduledVisit(
                    index + 1,
                    attractionId,
                    start,
                    end,
                    attraction.feeVnd(),
                    legMinutes,
                    waitMinutes
            ));
            previousEnd = end;
            from = attractionId;
        }
        return visits;
    }

    private Integer earliestOpenStart(List<Window> windows, int arrival, int duration) {
        return windows.stream()
                .filter(window -> duration <= window.end() - Math.max(arrival, window.start()))
                .map(window -> Math.max(arrival, window.start()))
                .min(Comparator.naturalOrder())
                .orElse(null);
    }

    private GeneratedItinerary buildResult(
            ItineraryCheck rules,
            List<LocalDate> sortedDates,
            Map<LocalDate, List<String>> planByDate
    ) {
        List<GeneratedDay> days = new ArrayList<>(sortedDates.size());
        List<PlanDay> planDays = new ArrayList<>(sortedDates.size());

        long totalCost = 0;
        int totalTravel = 0;
        int totalWaiting = 0;
        int totalVisit = 0;
        int totalCount = 0;

        for (LocalDate date : sortedDates) {
            List<String> ids = planByDate.get(date);
            List<ScheduledVisit> scheduled = scheduleDayVisits(rules, date, ids);
            if (scheduled == null) {
                scheduled = List.of();
            }
            int dayTravel = scheduled.stream().mapToInt(ScheduledVisit::legMinutes).sum();
            int dayWait = scheduled.stream().mapToInt(ScheduledVisit::waitMinutes).sum();
            int dayVisit = scheduled.stream().mapToInt(visit -> visit.end() - visit.start()).sum();
            long dayCost = scheduled.stream().mapToLong(ScheduledVisit::feeVnd).sum();
            String emptyReason = scheduled.isEmpty() ? resolveEmptyReason(rules, date) : null;

            days.add(new GeneratedDay(date, scheduled, dayTravel, dayWait, dayVisit, dayCost, emptyReason));
            planDays.add(new PlanDay(date, scheduled.stream().map(v -> new Visit(v.attractionId(), v.start())).toList()));

            totalCost = Math.addExact(totalCost, dayCost);
            totalTravel += dayTravel;
            totalWaiting += dayWait;
            totalVisit += dayVisit;
            totalCount += scheduled.size();
        }

        List<Violation> violations = violationPolicy.check(new ItineraryCheck(
                rules.budgetVnd(), rules.days(), rules.attractions(), rules.travelMinutes(), planDays
        ));
        boolean empty = totalCount == 0;
        boolean feasible = !empty && violations.isEmpty();

        return new GeneratedItinerary(
                List.copyOf(days),
                feasible,
                empty,
                totalCost,
                totalTravel,
                totalWaiting,
                totalVisit,
                violations
        );
    }

    private String resolveEmptyReason(ItineraryCheck rules, LocalDate date) {
        boolean anyOpenOnDate = rules.attractions().values().stream()
                .filter(AttractionRules::active)
                .anyMatch(attraction -> !attraction.openingWindows().getOrDefault(date, List.of()).isEmpty());
        if (!anyOpenOnDate) {
            return "Tất cả điểm tham quan đều đóng cửa trong ngày này.";
        }
        return "Không có điểm tham quan khả thi phù hợp với khung giờ, chặng đi hoặc ngân sách còn lại.";
    }

    private record InsertionCandidate(int travelDelta, int dayIndex, int startMinutes, int insertPosition) {
        boolean isBetterThan(InsertionCandidate other) {
            if (this.travelDelta != other.travelDelta) {
                return this.travelDelta < other.travelDelta;
            }
            if (this.dayIndex != other.dayIndex) {
                return this.dayIndex < other.dayIndex;
            }
            if (this.startMinutes != other.startMinutes) {
                return this.startMinutes < other.startMinutes;
            }
            return this.insertPosition < other.insertPosition;
        }
    }
}
