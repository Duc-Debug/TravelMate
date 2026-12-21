package vn.travelmate.application.service;

import vn.travelmate.application.port.in.CurrentSessionUseCase;
import vn.travelmate.application.port.in.RegisterTravelerUseCase;
import vn.travelmate.application.port.out.TravelerAccountRegistration;

public final class RegisterTravelerService implements RegisterTravelerUseCase {
    private final CurrentSessionUseCase sessions;
    private final TravelerAccountRegistration accounts;

    public RegisterTravelerService(CurrentSessionUseCase sessions, TravelerAccountRegistration accounts) {
        this.sessions = sessions;
        this.accounts = accounts;
    }

    @Override
    public RegistrationResult register(String email, String password) {
        if (sessions.currentSession().isPresent()) {
            return RegistrationResult.ALREADY_SIGNED_IN;
        }
        return accounts.createTraveler(email, password)
                ? RegistrationResult.CREATED
                : RegistrationResult.EMAIL_ALREADY_REGISTERED;
    }
}
