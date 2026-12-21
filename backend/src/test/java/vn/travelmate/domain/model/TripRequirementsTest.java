package vn.travelmate.domain.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import vn.travelmate.domain.exception.InvalidTripRequirements;
import vn.travelmate.domain.model.TripRequirements.Day;

class TripRequirementsTest {
    private static final LocalDate FIRST_DAY = LocalDate.of(2027, 6, 1);

    @Test
    void acceptsMultipleDaysWithDifferentTimeWindowsAndZeroBudget() {
        var days = List.of(new Day(FIRST_DAY, "station", LocalTime.of(8, 0), LocalTime.NOON),
                new Day(FIRST_DAY.plusDays(1), "station", LocalTime.of(9, 0), LocalTime.of(15, 0)));
        var requirements = new TripRequirements("hue", FIRST_DAY, FIRST_DAY.plusDays(1),
                days, Map.of("culture", 5), 0L);

        assertThat(requirements.days()).containsExactlyElementsOf(days);
        assertThat(requirements.interests()).containsEntry("culture", 5);
        assertThat(requirements.budgetVnd()).isZero();
    }

    @Test
    void reportsEachInvalidFieldInOneResponse() {
        var day = new Day(FIRST_DAY, "", LocalTime.of(17, 0), LocalTime.of(8, 0));

        assertThatThrownBy(() -> new TripRequirements("hue", FIRST_DAY, FIRST_DAY.minusDays(1),
                List.of(day), Map.of("culture", 6), -1L))
                .isInstanceOfSatisfying(InvalidTripRequirements.class, error -> assertThat(error.fields())
                        .containsOnlyKeys("endDate", "days[0].departurePointId", "days[0].endTime",
                                "interests.culture", "budgetVnd"));
    }

    @Test
    void rejectsAnIncompleteDateRangeAndMissingInterests() {
        var day = new Day(FIRST_DAY, "station", LocalTime.of(8, 0), LocalTime.NOON);

        assertThatThrownBy(() -> new TripRequirements("hue", FIRST_DAY, FIRST_DAY.plusDays(1),
                List.of(day), Map.of(), 0L))
                .isInstanceOfSatisfying(InvalidTripRequirements.class, error -> assertThat(error.fields())
                        .containsOnlyKeys("days", "interests"));
    }
}
