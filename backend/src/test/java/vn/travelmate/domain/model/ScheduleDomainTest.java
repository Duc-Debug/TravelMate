package vn.travelmate.domain.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import vn.travelmate.domain.exception.DomainException;
import vn.travelmate.domain.model.TravelLeg.FromKind;

class ScheduleDomainTest {
    @Test
    void acceptsSplitOpeningWindowsAndClosedDays() {
        var monday = new DayOpeningSchedule(DayOfWeek.MONDAY, true, List.of());
        var tuesday = new DayOpeningSchedule(DayOfWeek.TUESDAY, false, List.of(
                new OpeningWindow(LocalTime.of(13, 0), LocalTime.of(17, 0)),
                new OpeningWindow(LocalTime.of(8, 0), LocalTime.of(11, 0))
        ));

        assertThat(monday.closed()).isTrue();
        assertThat(tuesday.windows()).containsExactly(
                new OpeningWindow(LocalTime.of(8, 0), LocalTime.of(11, 0)),
                new OpeningWindow(LocalTime.of(13, 0), LocalTime.of(17, 0))
        );
    }

    @Test
    void rejectsReversedAndOverlappingOpeningWindows() {
        assertThatThrownBy(() -> new OpeningWindow(LocalTime.of(17, 0), LocalTime.of(15, 0)))
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("trước giờ đóng");

        assertThatThrownBy(() -> new DayOpeningSchedule(DayOfWeek.WEDNESDAY, false, List.of(
                new OpeningWindow(LocalTime.of(8, 0), LocalTime.of(11, 0)),
                new OpeningWindow(LocalTime.of(10, 0), LocalTime.of(12, 0))
        )))
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("chồng");
    }

    @Test
    void allowsZeroMinutesTravelLegAndRejectsNegativeMinutes() {
        var zeroLeg = new TravelLeg("danang", FromKind.ATTRACTION, "museum", "market", 0);
        assertThat(zeroLeg.minutes()).isZero();

        assertThatThrownBy(() -> new TravelLeg("danang", FromKind.ATTRACTION, "museum", "market", -1))
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("không được âm");
    }
}
