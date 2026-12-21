package vn.travelmate.application.service;

import java.time.Clock;
import java.time.Duration;
import java.util.Optional;
import vn.travelmate.application.port.in.CurrentSessionUseCase;
import vn.travelmate.application.port.in.SignInUseCase;
import vn.travelmate.application.port.in.SignOutUseCase;
import vn.travelmate.application.port.out.AccountAuthenticator;
import vn.travelmate.application.port.out.SessionStore;
import vn.travelmate.domain.model.AuthenticatedSession;

public final class SessionService implements SignInUseCase, SignOutUseCase, CurrentSessionUseCase {
    private final AccountAuthenticator accounts;
    private final SessionStore sessions;
    private final Clock clock;
    private final Duration lifetime;

    public SessionService(AccountAuthenticator accounts, SessionStore sessions, Clock clock, Duration lifetime) {
        if (lifetime.compareTo(Duration.ofSeconds(1)) < 0 || lifetime.compareTo(Duration.ofDays(1)) > 0) {
            throw new IllegalArgumentException("Session lifetime must be between 1 second and 1 day");
        }
        this.accounts = accounts;
        this.sessions = sessions;
        this.clock = clock;
        this.lifetime = lifetime;
    }

    @Override
    public Optional<AuthenticatedSession> signIn(String email, String password) {
        return accounts.authenticate(email, password).map(identity -> {
            var session = new AuthenticatedSession(identity, clock.instant().plus(lifetime));
            sessions.replace(session);
            return session;
        });
    }

    @Override
    public void signOut() {
        sessions.invalidate();
    }

    @Override
    public Optional<AuthenticatedSession> currentSession() {
        var session = sessions.current();
        if (session.isPresent() && !session.get().isValidAt(clock.instant())) {
            sessions.invalidate();
            return Optional.empty();
        }
        return session;
    }
}
