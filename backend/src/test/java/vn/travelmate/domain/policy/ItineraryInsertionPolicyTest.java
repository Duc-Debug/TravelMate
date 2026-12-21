package vn.travelmate.domain.policy;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import vn.travelmate.domain.model.ItineraryCheck;
import vn.travelmate.domain.model.ItineraryCheck.AttractionRules;
import vn.travelmate.domain.model.ItineraryCheck.DayRules;
import vn.travelmate.domain.model.ItineraryCheck.Leg;
import vn.travelmate.domain.model.ItineraryCheck.Window;
import vn.travelmate.domain.model.GeneratedItinerary.ScheduledVisit;

class ItineraryInsertionPolicyTest {
    private static final LocalDate DATE = LocalDate.of(2027, 6, 7);
    private final ItineraryInsertionPolicy planner = new ItineraryInsertionPolicy(new ItineraryViolationPolicy());

    @Test
    void waitsUntilOpeningAndUsesDirectedLegFromPreviousVisit() {
        var input = input(100_000, Map.of("A", attraction(60, 30_000, new Window(540, 720)),
                "B", attraction(30, 50_000, new Window(540, 720))),
                Map.of(new Leg("O", "A"), 20, new Leg("A", "B"), 25));

        var result = planner.generate(input, List.of("A", "B"));

        assertThat(result.feasible()).isTrue();
        assertThat(result.violations()).isEmpty();
        assertThat(result.totalFeeVnd()).isEqualTo(80_000);
        assertThat(result.days().getFirst().visits()).containsExactly(
                new ScheduledVisit("A", "O", 540, 600, 20, 40, 30_000),
                new ScheduledVisit("B", "A", 625, 655, 25, 0, 50_000));
    }

    @Test
    void insertsBeforeTheFirstVisitInSc01() {
        var input = input(100_000, Map.of("A", attraction(120, 50_000, new Window(540, 1020)),
                "B", attraction(60, 40_000, new Window(480, 600))),
                Map.of(new Leg("O", "A"), 15, new Leg("O", "B"), 15,
                        new Leg("A", "B"), 15, new Leg("B", "A"), 15));

        var result = planner.generate(input, List.of("A", "B"));

        assertThat(result.days().getFirst().visits()).extracting(ScheduledVisit::attractionId).containsExactly("B", "A");
        assertThat(result.days().getFirst().visits()).extracting(ScheduledVisit::start).containsExactly(495, 570);
        assertThat(result.violations()).isEmpty();
        assertThat(result.totalFeeVnd()).isEqualTo(90_000);
    }

    @Test
    void choosesMiddleInsertionWithSmallestTravelIncreaseAndRecalculatesFollowingVisit() {
        var attractions = Map.of("A", attraction(30, 0, new Window(480, 1020)),
                "B", attraction(30, 0, new Window(480, 1020)), "C", attraction(30, 0, new Window(480, 1020)));
        var input = input(0, attractions, Map.of(new Leg("O", "A"), 0, new Leg("A", "C"), 30,
                new Leg("A", "B"), 5, new Leg("B", "C"), 5, new Leg("C", "B"), 25));

        var result = planner.generate(input, List.of("A", "C", "B", "A"));

        assertThat(result.days().getFirst().visits()).extracting(ScheduledVisit::attractionId).containsExactly("A", "B", "C");
        assertThat(result.days().getFirst().visits()).extracting(ScheduledVisit::start).containsExactly(480, 515, 550);
        assertThat(result.days().getFirst().travelMinutes()).isEqualTo(10);
        assertThat(result.violations()).isEmpty();
    }

    @Test
    void keepsEmptyDaysAndRejectsClosedOrUnreachableAttractions() {
        var input = input(0, Map.of("A", attraction(30, 0), "B", attraction(30, 0, new Window(480, 1020)),
                "C", attraction(30, 1, new Window(480, 1020))),
                Map.of(new Leg("O", "A"), 0, new Leg("B", "O"), 0, new Leg("O", "C"), 0));

        var result = planner.generate(input, List.of("A", "B", "C"));

        assertThat(result.days()).singleElement().satisfies(day -> assertThat(day.visits()).isEmpty());
        assertThat(result.feasible()).isFalse();
        assertThat(result.violations()).isEmpty();
    }

    @Test
    void resolvesEqualTravelByEarlierDayThenEarlierStartAndPosition() {
        var next = DATE.plusDays(1);
        var hours = new Window(480, 1020);
        var attraction = new AttractionRules(true, 30, 0, Map.of(DATE, List.of(hours), next, List.of(hours)));
        var input = new ItineraryCheck(0, Map.of(next, new DayRules("O", hours), DATE, new DayRules("O", hours)),
                Map.of("A", attraction, "B", attraction), Map.of(new Leg("O", "A"), 0, new Leg("O", "B"), 0,
                new Leg("A", "B"), 0, new Leg("B", "A"), 0), List.of());

        var result = planner.generate(input, List.of("A", "B"));

        assertThat(result.days().getFirst().date()).isEqualTo(DATE);
        assertThat(result.days().getFirst().visits()).extracting(ScheduledVisit::attractionId).containsExactly("B", "A");
        assertThat(result.days().getLast().visits()).isEmpty();
    }

    private static AttractionRules attraction(int duration, long fee, Window... windows) {
        return new AttractionRules(true, duration, fee, Map.of(DATE, List.of(windows)));
    }

    private static ItineraryCheck input(long budget, Map<String, AttractionRules> attractions, Map<Leg, Integer> legs) {
        return new ItineraryCheck(budget, Map.of(DATE, new DayRules("O", new Window(480, 1020))), attractions, legs, List.of());
    }
}
