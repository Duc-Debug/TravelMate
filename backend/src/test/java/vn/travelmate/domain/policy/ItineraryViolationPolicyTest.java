package vn.travelmate.domain.policy;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import vn.travelmate.domain.model.ItineraryCheck;
import vn.travelmate.domain.model.ItineraryCheck.AttractionRules;
import vn.travelmate.domain.model.ItineraryCheck.Code;
import vn.travelmate.domain.model.ItineraryCheck.Leg;
import vn.travelmate.domain.model.ItineraryCheck.Location;
import vn.travelmate.domain.model.ItineraryCheck.PlanDay;
import vn.travelmate.domain.model.ItineraryCheck.Violation;
import vn.travelmate.domain.model.ItineraryCheck.Visit;
import vn.travelmate.domain.model.ItineraryCheck.Window;

class ItineraryViolationPolicyTest {
    private static final LocalDate DATE = LocalDate.of(2027, 6, 7);
    private static final LocalDate NEXT_DATE = DATE.plusDays(1);
    private final ItineraryViolationPolicy policy = new ItineraryViolationPolicy();

    @Test
    void acceptsExactClosingDailyLimitAndBudget() {
        assertThat(policy.check(input(90000, day("A", 540, "B", 615)))).isEmpty();
    }

    @Test
    void reportsOpeningDayAndBudgetViolationsAtTheirOwnScope() {
        assertThat(policy.check(input(89999, day("A", 540, "B", 616)))).containsExactly(
                Violation.at(Code.OPENING_HOURS, new Location(DATE, "B", 2)),
                Violation.at(Code.DAY_LIMIT, new Location(DATE, null, null)),
                Violation.overBudget(1));
    }

    @Test
    void reportsMissingDirectedLegAndDuplicateTogether() {
        var plan = new PlanDay(DATE, List.of(new Visit("A", null), new Visit("B", null), new Visit("A", null)));
        assertThat(policy.check(input(200000, plan))).containsExactly(
                Violation.at(Code.DUPLICATE_VISIT, new Location(DATE, "A", 3)),
                Violation.onLeg(Code.MISSING_TRAVEL_LEG, new Location(DATE, "A", 3), new Leg("B", "A"), null));
    }

    @Test
    void reportsTheExactTravelShortfall() {
        assertThat(policy.check(input(90000, day("A", 540, "B", 605)))).containsExactly(
                Violation.onLeg(Code.INSUFFICIENT_TRAVEL_TIME, new Location(DATE, "B", 2), new Leg("A", "B"), 10));
    }

    @Test
    void keepsBudgetAndDuplicateChecksAcrossDays() {
        var first = new PlanDay(DATE, List.of(new Visit("A", null)));
        var second = new PlanDay(NEXT_DATE, List.of(new Visit("A", null)));
        assertThat(policy.check(input(90000, first, second))).containsExactly(
                Violation.at(Code.DUPLICATE_VISIT, new Location(NEXT_DATE, "A", 1)), Violation.overBudget(10000));
    }

    @Test
    void waitsUntilAnOpeningWindowCanContainTheEntireVisit() {
        var day = new PlanDay(DATE, List.of(new Visit("A", null)));
        var input = new ItineraryCheck("origin", 0, Map.of(DATE, new Window(480, 720)),
                Map.of("A", new AttractionRules(true, 60, 0,
                        Map.of(DATE, List.of(new Window(480, 510), new Window(600, 660))))),
                Map.of(new Leg("origin", "A"), 0), List.of(day));
        assertThat(policy.check(input)).isEmpty();
    }

    private PlanDay day(String firstId, int firstStart, String secondId, int secondStart) {
        return new PlanDay(DATE, List.of(new Visit(firstId, firstStart), new Visit(secondId, secondStart)));
    }

    private ItineraryCheck input(long budget, PlanDay... plan) {
        var window = new Window(480, 660);
        var windows = Map.of(DATE, List.of(window), NEXT_DATE, List.of(window));
        return new ItineraryCheck("origin", budget, Map.of(DATE, window, NEXT_DATE, window),
                Map.of("A", new AttractionRules(true, 60, 50000, windows),
                       "B", new AttractionRules(true, 45, 40000, windows)),
                Map.of(new Leg("origin", "A"), 0, new Leg("origin", "B"), 0, new Leg("A", "B"), 15),
                List.of(plan));
    }
}
