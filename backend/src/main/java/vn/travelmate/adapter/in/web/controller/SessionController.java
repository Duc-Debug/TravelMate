package vn.travelmate.adapter.in.web.controller;

import jakarta.servlet.http.HttpServletRequest;
import java.time.Instant;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import vn.travelmate.adapter.in.web.exception.SessionApiException;
import vn.travelmate.adapter.in.web.validation.CredentialsRequestValidator;
import vn.travelmate.application.port.in.CurrentSessionUseCase;
import vn.travelmate.application.port.in.SignInUseCase;
import vn.travelmate.application.port.in.SignOutUseCase;
import vn.travelmate.domain.model.AuthenticatedSession;

@RestController
@RequestMapping("/api/session")
public class SessionController {
    private final SignInUseCase signIn;
    private final SignOutUseCase signOut;
    private final CurrentSessionUseCase sessions;

    public SessionController(SignInUseCase signIn, SignOutUseCase signOut, CurrentSessionUseCase sessions) {
        this.signIn = signIn;
        this.signOut = signOut;
        this.sessions = sessions;
    }

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<SessionResponse> create(
            @RequestHeader(name = CredentialsRequestValidator.REQUEST_HEADER, required = false) String requestHeader,
            @RequestBody SignInRequest credentials) {
        CredentialsRequestValidator.requireSessionHeader(requestHeader);
        String email = CredentialsRequestValidator.normalizeAndValidateEmail(credentials.email());
        String password = CredentialsRequestValidator.validatePassword(credentials.password());
        var session = signIn.signIn(email, password).orElseThrow(SessionApiException::invalidCredentials);
        return sessionResponse(session);
    }

    @GetMapping
    public ResponseEntity<SessionResponse> current() {
        return sessionResponse(sessions.currentSession().orElseThrow(SessionApiException::signInRequired));
    }

    @DeleteMapping
    public ResponseEntity<Void> delete(
            @RequestHeader(name = CredentialsRequestValidator.REQUEST_HEADER, required = false) String requestHeader,
            HttpServletRequest request) {
        CredentialsRequestValidator.requireSessionHeader(requestHeader);
        signOut.signOut();
        var cookie = ResponseCookie.from("TRAVELMATE_SESSION", "").path("/").httpOnly(true)
                .secure(request.isSecure()).sameSite("Lax").maxAge(0).build();
        return ResponseEntity.noContent().cacheControl(CacheControl.noStore())
                .header(HttpHeaders.SET_COOKIE, cookie.toString()).build();
    }

    private static ResponseEntity<SessionResponse> sessionResponse(AuthenticatedSession session) {
        var identity = session.identity();
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(new SessionResponse(identity.email(), identity.role().name(), session.expiresAt()));
    }

    public record SignInRequest(String email, String password) {
        @Override
        public String toString() {
            return "SignInRequest";
        }
    }

    public record SessionResponse(String email, String role, Instant expiresAt) {
    }
}
