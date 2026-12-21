package vn.travelmate.application.port.in;

import java.util.Optional;
import vn.travelmate.domain.model.AuthenticatedSession;

public interface SignInUseCase {
    Optional<AuthenticatedSession> signIn(String email, String password);
}
