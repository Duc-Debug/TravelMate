package vn.travelmate.domain.model;

import java.time.DayOfWeek;
import java.util.Comparator;
import java.util.List;
import vn.travelmate.domain.exception.DomainException;
import vn.travelmate.domain.validation.DomainGuards;

public record DayOpeningSchedule(DayOfWeek dayOfWeek, boolean closed, List<OpeningWindow> windows) {
    public DayOpeningSchedule {
        dayOfWeek = DomainGuards.requireNonNull(dayOfWeek, "INVALID_DAY_OF_WEEK", "Ngày trong tuần không hợp lệ.");
        windows = windows == null ? List.of() : List.copyOf(windows);
        if (closed && !windows.isEmpty()) {
            throw new DomainException("INVALID_OPENING_WINDOW", "Ngày nghỉ không được có khung giờ mở cửa.");
        }
        if (!closed && windows.size() > 1) {
            var sorted = windows.stream()
                    .sorted(Comparator.comparing(OpeningWindow::openTime).thenComparing(OpeningWindow::closeTime))
                    .toList();
            for (int i = 1; i < sorted.size(); i++) {
                if (sorted.get(i).openTime().isBefore(sorted.get(i - 1).closeTime())) {
                    throw new DomainException("OVERLAPPING_OPENING_WINDOW",
                            "Các khung giờ mở cửa trong ngày không được chồng lên nhau.");
                }
            }
            windows = sorted;
        }
    }
}
