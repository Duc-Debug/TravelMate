package vn.travelmate.application.port.in;

import java.util.Optional;
import vn.travelmate.domain.model.AuthenticatedSession;

public interface CurrentSessionUseCase {
    Optional<AuthenticatedSession> currentSession();
}
