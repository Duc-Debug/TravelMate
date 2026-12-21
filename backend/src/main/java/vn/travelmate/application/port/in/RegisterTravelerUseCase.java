package vn.travelmate.application.port.in;

public interface RegisterTravelerUseCase {
    RegistrationResult register(String email, String password);

    enum RegistrationResult {
        CREATED, EMAIL_ALREADY_REGISTERED, ALREADY_SIGNED_IN
    }
}
