package vn.travelmate.adapter.in.web;

import jakarta.servlet.http.HttpServletRequest;
import java.time.Instant;
import java.util.Locale;
import java.util.regex.Pattern;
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
import vn.travelmate.application.port.in.CurrentSessionUseCase;
import vn.travelmate.application.port.in.SignInUseCase;
import vn.travelmate.application.port.in.SignOutUseCase;
import vn.travelmate.domain.AuthenticatedSession;

@RestController
@RequestMapping("/api/session")
public class SessionController {
    private static final Pattern EMAIL = Pattern.compile("[^\\s@]+@[^\\s@]+\\.[^\\s@]+");
    static final String REQUEST_HEADER = "X-TravelMate-Request";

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
            @RequestHeader(name = REQUEST_HEADER, required = false) String requestHeader,
            @RequestBody SignInRequest credentials) {
        requireRequestHeader(requestHeader);
        String email = credentials.email() == null ? "" : credentials.email().strip().toLowerCase(Locale.ROOT);
        if (email.length() > 254 || !EMAIL.matcher(email).matches()) {
            throw SessionApiException.invalidField("email", "Nhập địa chỉ email hợp lệ.");
        }
        if (credentials.password() == null || credentials.password().isEmpty()
                || credentials.password().length() > 256) {
            throw SessionApiException.invalidField("password", "Nhập mật khẩu từ 1 đến 256 ký tự.");
        }
        var session = signIn.signIn(email, credentials.password()).orElseThrow(SessionApiException::invalidCredentials);
        return sessionResponse(session);
    }

    @GetMapping
    public ResponseEntity<SessionResponse> current() {
        return sessionResponse(sessions.currentSession().orElseThrow(SessionApiException::signInRequired));
    }

    @DeleteMapping
    public ResponseEntity<Void> delete(
            @RequestHeader(name = REQUEST_HEADER, required = false) String requestHeader,
            HttpServletRequest request) {
        requireRequestHeader(requestHeader);
        signOut.signOut();
        var cookie = ResponseCookie.from("TRAVELMATE_SESSION", "").path("/").httpOnly(true)
                .secure(request.isSecure()).sameSite("Lax").maxAge(0).build();
        return ResponseEntity.noContent().cacheControl(CacheControl.noStore())
                .header(HttpHeaders.SET_COOKIE, cookie.toString()).build();
    }

    private static void requireRequestHeader(String value) {
        if (!"1".equals(value)) {
            throw SessionApiException.csrfRejected();
        }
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
