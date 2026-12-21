package vn.travelmate.application.port.out;

import java.util.Optional;
import vn.travelmate.domain.AuthenticatedSession;

public interface SessionStore {
    Optional<AuthenticatedSession> current();
    void replace(AuthenticatedSession session);
    void invalidate();
}
