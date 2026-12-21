package vn.travelmate.domain.policy;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import vn.travelmate.domain.model.GeneratedItinerary;
import vn.travelmate.domain.model.ItineraryCheck;
import vn.travelmate.domain.model.ItineraryCheck.AttractionRules;
import vn.travelmate.domain.model.ItineraryCheck.DayRules;
import vn.travelmate.domain.model.ItineraryCheck.Leg;
import vn.travelmate.domain.model.ItineraryCheck.Window;

class InsertionPlannerStrategyTest {
    private static final LocalDate DAY_1 = LocalDate.of(2027, 6, 7);
    private static final LocalDate DAY_2 = LocalDate.of(2027, 6, 8);

    private final InsertionPlannerStrategy planner = new InsertionPlannerStrategy(new ItineraryViolationPolicy());

    @Test
    void schedulesEarliestOpeningWithWaitingMinutesAndZeroViolations() {
        var rules = new ItineraryCheck(
                100_000L,
                Map.of(DAY_1, new DayRules("O", new Window(8 * 60, 17 * 60))),
                Map.of("A", new AttractionRules(true, 60, 50_000L, Map.of(DAY_1, List.of(new Window(9 * 60, 17 * 60))))),
                Map.of(new Leg("O", "A"), 20),
                List.of()
        );

        GeneratedItinerary result = planner.generate(rules, List.of("A"));

        assertThat(result.feasible()).isTrue();
        assertThat(result.empty()).isFalse();
        assertThat(result.canConfirm()).isTrue();
        assertThat(result.violations()).isEmpty();
        assertThat(result.days()).hasSize(1);
        var visit = result.days().getFirst().visits().getFirst();
        assertThat(visit.order()).isEqualTo(1);
        assertThat(visit.attractionId()).isEqualTo("A");
        assertThat(visit.start()).isEqualTo(9 * 60);
        assertThat(visit.end()).isEqualTo(10 * 60);
        assertThat(visit.feeVnd()).isEqualTo(50_000L);
        assertThat(visit.legMinutes()).isEqualTo(20);
        assertThat(visit.waitMinutes()).isEqualTo(40);
    }

    @Test
    void marksEmptyDayAndBlocksConfirmationWhenAllAttractionsAreClosed() {
        var rules = new ItineraryCheck(
                100_000L,
                Map.of(DAY_1, new DayRules("O", new Window(8 * 60, 17 * 60))),
                Map.of("A", new AttractionRules(true, 60, 50_000L, Map.of())),
                Map.of(new Leg("O", "A"), 15),
                List.of()
        );

        GeneratedItinerary result = planner.generate(rules, List.of("A"));

        assertThat(result.empty()).isTrue();
        assertThat(result.feasible()).isFalse();
        assertThat(result.canConfirm()).isFalse();
        assertThat(result.days().getFirst().visits()).isEmpty();
        assertThat(result.days().getFirst().emptyReason()).contains("đóng cửa");
    }

    @Test
    void chainsNextVisitUsingLegMinutesAfterPreviousVisit() {
        var rules = new ItineraryCheck(
                200_000L,
                Map.of(DAY_1, new DayRules("O", new Window(8 * 60, 17 * 60))),
                Map.of(
                        "A", new AttractionRules(true, 60, 30_000L, Map.of(DAY_1, List.of(new Window(9 * 60, 12 * 60)))),
                        "B", new AttractionRules(true, 30, 20_000L, Map.of(DAY_1, List.of(new Window(9 * 60, 12 * 60))))
                ),
                Map.of(
                        new Leg("O", "A"), 60,
                        new Leg("A", "B"), 25,
                        new Leg("O", "B"), 100,
                        new Leg("B", "A"), 50
                ),
                List.of()
        );

        GeneratedItinerary result = planner.generate(rules, List.of("A", "B"));

        var visits = result.days().getFirst().visits();
        assertThat(visits).extracting(GeneratedItinerary.ScheduledVisit::attractionId).containsExactly("A", "B");
        assertThat(visits.get(0).start()).isEqualTo(9 * 60);
        assertThat(visits.get(0).end()).isEqualTo(10 * 60);
        assertThat(visits.get(1).start()).isEqualTo(10 * 60 + 25);
        assertThat(visits.get(1).end()).isEqualTo(10 * 60 + 55);
        assertThat(visits.get(1).legMinutes()).isEqualTo(25);
        assertThat(visits.get(1).waitMinutes()).isZero();
    }

    @Test
    void insertsBBeforeAInScenarioSc01() {
        // SC-01: A opens 09:00-17:00 (120m), B opens 08:00-10:00 (60m), all legs 15m, budget 100,000 VND.
        var rules = new ItineraryCheck(
                100_000L,
                Map.of(DAY_1, new DayRules("O", new Window(8 * 60, 17 * 60))),
                Map.of(
                        "A", new AttractionRules(true, 120, 50_000L, Map.of(DAY_1, List.of(new Window(9 * 60, 17 * 60)))),
                        "B", new AttractionRules(true, 60, 40_000L, Map.of(DAY_1, List.of(new Window(8 * 60, 10 * 60))))
                ),
                Map.of(
                        new Leg("O", "A"), 15,
                        new Leg("O", "B"), 15,
                        new Leg("A", "B"), 15,
                        new Leg("B", "A"), 15
                ),
                List.of()
        );

        GeneratedItinerary result = planner.generate(rules, List.of("A", "B"));

        assertThat(result.feasible()).isTrue();
        assertThat(result.violations()).isEmpty();
        assertThat(result.days().getFirst().visits())
                .extracting(GeneratedItinerary.ScheduledVisit::attractionId)
                .containsExactly("B", "A");
    }

    @Test
    void breaksEqualTravelDeltaTiesByEarlierDayThenEarlierStart() {
        var rules = new ItineraryCheck(
                100_000L,
                Map.of(
                        DAY_1, new DayRules("O", new Window(8 * 60, 12 * 60)),
                        DAY_2, new DayRules("O", new Window(8 * 60, 12 * 60))
                ),
                Map.of(
                        "A", new AttractionRules(true, 60, 20_000L, Map.of(
                                DAY_1, List.of(new Window(8 * 60, 12 * 60)),
                                DAY_2, List.of(new Window(8 * 60, 12 * 60))
                        ))
                ),
                Map.of(new Leg("O", "A"), 15),
                List.of()
        );

        GeneratedItinerary result = planner.generate(rules, List.of("A"));

        assertThat(result.days().get(0).visits()).hasSize(1);
        assertThat(result.days().get(1).visits()).isEmpty();
    }
}
