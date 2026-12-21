package vn.travelmate.domain;

import java.time.Instant;

public record AuthenticatedSession(AccountIdentity identity, Instant expiresAt) {
    public boolean isValidAt(Instant now) {
        return now.isBefore(expiresAt);
    }
}
