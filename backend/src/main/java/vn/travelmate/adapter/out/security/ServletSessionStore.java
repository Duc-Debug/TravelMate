package vn.travelmate.adapter.out.security;

import jakarta.servlet.http.HttpServletRequest;
import java.time.Duration;
import java.util.Optional;
import vn.travelmate.application.port.out.SessionStore;
import vn.travelmate.domain.model.AuthenticatedSession;

public final class ServletSessionStore implements SessionStore {
    private static final String IDENTITY = AuthenticatedSession.class.getName();

    private final HttpServletRequest request;
    private final int lifetimeSeconds;

    public ServletSessionStore(HttpServletRequest request, Duration lifetime) {
        this.request = request;
        this.lifetimeSeconds = Math.toIntExact(lifetime.toSeconds() + (lifetime.toNanosPart() == 0 ? 0 : 1));
    }

    @Override
    public Optional<AuthenticatedSession> current() {
        var session = request.getSession(false);
        if (session == null) {
            return Optional.empty();
        }
        try {
            return Optional.ofNullable((AuthenticatedSession) session.getAttribute(IDENTITY));
        } catch (IllegalStateException alreadyInvalidated) {
            return Optional.empty();
        }
    }

    @Override
    public void replace(AuthenticatedSession identity) {
        invalidate();
        var session = request.getSession();
        session.setMaxInactiveInterval(lifetimeSeconds);
        session.setAttribute(IDENTITY, identity);
    }

    @Override
    public void invalidate() {
        var session = request.getSession(false);
        if (session != null) {
            try {
                session.invalidate();
            } catch (IllegalStateException alreadyInvalidated) {
                return;
            }
        }
    }
}
