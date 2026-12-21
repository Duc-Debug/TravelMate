package vn.travelmate.domain.model;

import java.time.Instant;
import vn.travelmate.domain.validation.DomainGuards;

public record AuthenticatedSession(AccountIdentity identity, Instant expiresAt) {
    public AuthenticatedSession {
        identity = DomainGuards.requireNonNull(identity, "INVALID_SESSION_IDENTITY", "Phiên phải gắn với tài khoản.");
        expiresAt = DomainGuards.requireNonNull(expiresAt, "INVALID_SESSION_EXPIRY", "Thời điểm hết hạn không hợp lệ.");
    }

    public boolean isValidAt(Instant now) {
        return now.isBefore(expiresAt);
    }
}
