package vn.travelmate.domain.policy;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import vn.travelmate.domain.model.GeneratedItinerary;
import vn.travelmate.domain.model.GeneratedItinerary.Day;
import vn.travelmate.domain.model.GeneratedItinerary.ScheduledVisit;
import vn.travelmate.domain.model.ItineraryCheck;
import vn.travelmate.domain.model.ItineraryCheck.Leg;

public final class ItineraryInsertionPolicy {
    private static final Comparator<Insertion> ORDER = Comparator.comparingInt(Insertion::additionalTravel)
            .thenComparing(insertion -> insertion.day().date())
            .thenComparingInt(Insertion::start)
            .thenComparingInt(Insertion::position);

    private final ItineraryViolationPolicy checker;

    public ItineraryInsertionPolicy(ItineraryViolationPolicy checker) {
        this.checker = checker;
    }

    public GeneratedItinerary generate(ItineraryCheck input, List<String> rankedIds) {
        var days = new ArrayList<>(input.days().keySet().stream().sorted().map(date -> new Day(date, List.of())).toList());
        var visited = new HashSet<String>();
        long totalFee = 0;
        for (String id : rankedIds) {
            var attraction = input.attractions().get(id);
            if (attraction == null || !attraction.active() || !visited.add(id)
                    || attraction.feeVnd() > input.budgetVnd() - totalFee) {
                continue;
            }
            var insertion = bestInsertion(input, days, id);
            if (insertion.isPresent()) {
                var best = insertion.orElseThrow();
                days.set(best.dayIndex(), best.day());
                totalFee += attraction.feeVnd();
            }
        }
        var plan = days.stream().map(Day::plan).toList();
        var checked = new ItineraryCheck(input.budgetVnd(), input.days(), input.attractions(), input.travelMinutes(), plan);
        return new GeneratedItinerary(days, totalFee, checker.check(checked));
    }

    private Optional<Insertion> bestInsertion(ItineraryCheck input, List<Day> days, String id) {
        Insertion best = null;
        for (int dayIndex = 0; dayIndex < days.size(); dayIndex++) {
            var day = days.get(dayIndex);
            var order = day.visits().stream().map(ScheduledVisit::attractionId).toList();
            for (int position = 0; position <= order.size(); position++) {
                var proposed = new ArrayList<>(order);
                proposed.add(position, id);
                var scheduled = schedule(input, day.date(), proposed);
                if (scheduled.isEmpty()) continue;
                var candidate = scheduled.orElseThrow();
                var insertion = new Insertion(dayIndex, position, candidate,
                        candidate.travelMinutes() - day.travelMinutes(), candidate.visits().get(position).start());
                if (best == null || ORDER.compare(insertion, best) < 0) best = insertion;
            }
        }
        return Optional.ofNullable(best);
    }

    private Optional<Day> schedule(ItineraryCheck input, LocalDate date, List<String> orderedIds) {
        var rules = input.days().get(date);
        var visits = new ArrayList<ScheduledVisit>();
        String from = rules.startPointId();
        int previousEnd = rules.hours().start();
        for (String id : orderedIds) {
            var attraction = input.attractions().get(id);
            Integer travel = input.travelMinutes().get(new Leg(from, id));
            if (travel == null || travel > rules.hours().end() - previousEnd) return Optional.empty();
            int arrival = previousEnd + travel;
            var start = attraction.openingWindows().getOrDefault(date, List.of()).stream()
                    .mapToInt(window -> {
                        int earliest = Math.max(arrival, window.start());
                        int latestEnd = Math.min(window.end(), rules.hours().end());
                        return attraction.visitMinutes() <= latestEnd - earliest ? earliest : Integer.MAX_VALUE;
                    }).min().orElse(Integer.MAX_VALUE);
            if (start == Integer.MAX_VALUE) return Optional.empty();
            int end = start + attraction.visitMinutes();
            visits.add(new ScheduledVisit(id, from, start, end, travel, start - arrival, attraction.feeVnd()));
            previousEnd = end;
            from = id;
        }
        return Optional.of(new Day(date, visits));
    }

    private record Insertion(int dayIndex, int position, Day day, int additionalTravel, int start) {}
}
