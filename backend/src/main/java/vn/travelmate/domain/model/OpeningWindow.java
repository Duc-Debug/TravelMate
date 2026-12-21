package vn.travelmate.domain.model;

import java.time.LocalTime;
import vn.travelmate.domain.exception.DomainException;
import vn.travelmate.domain.validation.DomainGuards;

public record OpeningWindow(LocalTime openTime, LocalTime closeTime) {
    public OpeningWindow {
        openTime = DomainGuards.requireNonNull(openTime, "INVALID_OPENING_WINDOW", "Hãy nhập giờ mở cửa.");
        closeTime = DomainGuards.requireNonNull(closeTime, "INVALID_OPENING_WINDOW", "Hãy nhập giờ đóng cửa.");
        if (!openTime.isBefore(closeTime)) {
            throw new DomainException("INVALID_OPENING_WINDOW", "Giờ mở cửa phải trước giờ đóng cửa.");
        }
    }
}
