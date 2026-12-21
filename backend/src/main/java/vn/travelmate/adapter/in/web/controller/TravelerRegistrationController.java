package vn.travelmate.adapter.in.web.controller;

import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import vn.travelmate.adapter.in.web.exception.SessionApiException;
import vn.travelmate.adapter.in.web.validation.CredentialsRequestValidator;
import vn.travelmate.application.port.in.RegisterTravelerUseCase;

@RestController
@RequestMapping("/api/accounts")
public class TravelerRegistrationController {
    private final RegisterTravelerUseCase registration;

    public TravelerRegistrationController(RegisterTravelerUseCase registration) {
        this.registration = registration;
    }

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Void> create(
            @RequestHeader(name = CredentialsRequestValidator.REQUEST_HEADER, required = false) String requestHeader,
            @RequestBody RegistrationRequest request) {
        CredentialsRequestValidator.requireRegistrationHeader(requestHeader);
        String email = CredentialsRequestValidator.validateRegistrationEmail(request.email());
        String password = CredentialsRequestValidator.validateRegistrationPassword(request.password());
        return switch (registration.register(email, password)) {
            case CREATED -> ResponseEntity.status(HttpStatus.CREATED).cacheControl(CacheControl.noStore()).build();
            case EMAIL_ALREADY_REGISTERED -> throw SessionApiException.emailAlreadyRegistered();
            case ALREADY_SIGNED_IN -> throw SessionApiException.alreadySignedIn();
        };
    }

    public record RegistrationRequest(String email, String password) {
        @Override
        public String toString() {
            return "RegistrationRequest";
        }
    }
}
