package vn.travelmate.application.port.in;

import java.util.Optional;
import vn.travelmate.domain.AuthenticatedSession;

public interface CurrentSessionUseCase {
    Optional<AuthenticatedSession> currentSession();
}
