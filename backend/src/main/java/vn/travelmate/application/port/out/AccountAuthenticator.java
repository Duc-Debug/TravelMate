package vn.travelmate.application.port.out;

import java.util.Optional;
import vn.travelmate.domain.model.AccountIdentity;

public interface AccountAuthenticator {
    Optional<AccountIdentity> authenticate(String email, String password);
}
