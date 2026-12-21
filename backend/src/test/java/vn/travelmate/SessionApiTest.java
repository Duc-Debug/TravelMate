package vn.travelmate;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpResponse;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class SessionApiTest {
    private static final Instant START = Instant.parse("2027-06-05T09:00:00Z");
    private static final String TRAVELER_EMAIL = "traveler@example.test";
    private static final String ADMIN_EMAIL = "admin@example.test";
    private static final String TRAVELER_PASSWORD = UUID.randomUUID().toString();
    private static final String ADMIN_PASSWORD = UUID.randomUUID().toString();

    @TempDir
    static Path directory;

    @LocalServerPort
    private int port;

    @Autowired
    private TestClock clock;

    private final HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();

    @DynamicPropertySource
    static void configuration(DynamicPropertyRegistry registry) {
        registry.add("travelmate.sqlite.path", () -> directory.resolve("session-test.sqlite3").toString());
        registry.add("travelmate.demo.enabled", () -> "true");
        registry.add("travelmate.demo.traveler-password", () -> TRAVELER_PASSWORD);
        registry.add("travelmate.demo.administrator-password", () -> ADMIN_PASSWORD);
    }

    @BeforeEach
    void resetClock() {
        clock.set(START);
    }

    @Test
    void signsInBothRolesAndRestoresTheSameIdentity() throws Exception {
        var traveler = signIn(TRAVELER_EMAIL, TRAVELER_PASSWORD);
        assertThat(traveler.statusCode()).isEqualTo(200);
        assertThat(traveler.body()).contains(TRAVELER_EMAIL, "TRAVELER");
        assertThat(traveler.headers().firstValue("Set-Cookie").orElseThrow())
                .contains("HttpOnly", "SameSite=Lax", "Path=/");
        var travelerSession = get("/api/session", cookie(traveler));
        assertThat(travelerSession.statusCode()).isEqualTo(200);
        assertThat(travelerSession.body()).isEqualTo(traveler.body());
        assertThat(travelerSession.headers().firstValue("Cache-Control")).contains("no-store");
        assertThat(get("/api/trips", cookie(traveler)).body()).contains("Một ngày ở Đà Nẵng");

        var admin = signIn(ADMIN_EMAIL, ADMIN_PASSWORD);
        assertThat(admin.statusCode()).isEqualTo(200);
        assertThat(admin.body()).contains(ADMIN_EMAIL, "ADMINISTRATOR");
        assertThat(get("/api/session", cookie(admin)).body()).isEqualTo(admin.body());
        assertThat(get("/api/trips", cookie(admin)).body()).isEqualTo("[]");
        assertThat(get("/api/attractions", null).statusCode()).isEqualTo(200);
        assertThat(get("/api/health", null).statusCode()).isEqualTo(200);
    }

    @Test
    void rejectsInvalidCredentialsWithoutCreatingASession() throws Exception {
        var rejected = signIn(TRAVELER_EMAIL, ADMIN_PASSWORD);
        assertThat(rejected.statusCode()).isEqualTo(401);
        assertThat(rejected.body()).contains("INVALID_CREDENTIALS");
        assertThat(rejected.headers().firstValue("Set-Cookie")).isEmpty();
        assertThat(get("/api/session", null).statusCode()).isEqualTo(401);
        assertThat(get("/api/trips", null).body()).contains("SIGN_IN_REQUIRED").doesNotContain("Đà Nẵng");

        var unknown = signIn("unknown@example.test", ADMIN_PASSWORD);
        assertThat(unknown.body()).isEqualTo(rejected.body());
        var invalid = signIn("invalid", ADMIN_PASSWORD);
        assertThat(invalid.statusCode()).isEqualTo(400);
        assertThat(invalid.body()).contains("INVALID_INPUT", "email");
    }

    @Test
    void endsSessionOnLogoutAndRejectsOldCookie() throws Exception {
        var cookie = cookie(signIn(TRAVELER_EMAIL, TRAVELER_PASSWORD));
        var rejected = send(request("/api/session").header("Cookie", cookie).DELETE().build());
        assertThat(rejected.statusCode()).isEqualTo(403);
        assertThat(get("/api/session", cookie).statusCode()).isEqualTo(200);

        var logout = send(request("/api/session").header("Cookie", cookie)
                .header("X-TravelMate-Request", "1").DELETE().build());
        assertThat(logout.statusCode()).isEqualTo(204);
        assertThat(logout.headers().firstValue("Set-Cookie").orElseThrow()).contains("Max-Age=0");
        var oldSession = get("/api/trips", cookie);
        assertThat(oldSession.statusCode()).isEqualTo(401);
        assertThat(oldSession.body()).contains("SIGN_IN_REQUIRED").doesNotContain("Đà Nẵng");
        assertThat(get("/api/session", cookie).statusCode()).isEqualTo(401);
    }

    @Test
    void rejectsSessionAtAbsoluteExpiryAndPreservesSavedItinerary() throws Exception {
        var cookie = cookie(signIn(TRAVELER_EMAIL, TRAVELER_PASSWORD));
        var saved = get("/api/trips", cookie);
        assertThat(saved.statusCode()).isEqualTo(200);
        assertThat(saved.body()).contains("Bảo tàng Điêu khắc Chăm");

        clock.set(START.plusSeconds(1799));
        assertThat(get("/api/session", cookie).statusCode()).isEqualTo(200);
        clock.set(START.plusSeconds(1800));
        var expired = get("/api/trips", cookie);
        assertThat(expired.statusCode()).isEqualTo(401);
        assertThat(expired.body()).contains("SIGN_IN_REQUIRED").doesNotContain("Điêu khắc Chăm");

        var newCookie = cookie(signIn(TRAVELER_EMAIL, TRAVELER_PASSWORD));
        assertThat(newCookie).isNotEqualTo(cookie);
        assertThat(get("/api/trips", newCookie).body()).isEqualTo(saved.body());
    }

    @Test
    void rejectsUnmarkedSessionWritesAndReplacesExistingSessionAfterSuccessfulSignIn() throws Exception {
        var unmarked = send(request("/api/session").header("Content-Type", "application/json")
                .POST(BodyPublishers.ofString(credentials(TRAVELER_EMAIL, TRAVELER_PASSWORD))).build());
        assertThat(unmarked.statusCode()).isEqualTo(403);
        assertThat(unmarked.headers().firstValue("Set-Cookie")).isEmpty();

        var first = cookie(signIn(TRAVELER_EMAIL, TRAVELER_PASSWORD));
        var second = cookie(send(request("/api/session").header("Cookie", first)
                .header("Content-Type", "application/json").header("X-TravelMate-Request", "1")
                .POST(BodyPublishers.ofString(credentials(ADMIN_EMAIL, ADMIN_PASSWORD))).build()));
        assertThat(second).isNotEqualTo(first);
        assertThat(get("/api/session", first).statusCode()).isEqualTo(401);
        assertThat(get("/api/session", second).body()).contains(ADMIN_EMAIL);
    }

    @Test
    void registrationCreatesATravelerWhoCanSignIn() throws Exception {
        String email = "new-traveler@example.test";
        String password = UUID.randomUUID().toString();
        var response = register("  NEW-TRAVELER@example.test  ", password, null);

        assertThat(response.statusCode()).isEqualTo(201);
        assertThat(response.headers().firstValue("Set-Cookie")).isEmpty();
        assertThat(response.headers().firstValue("Cache-Control")).contains("no-store");
        var session = signIn(email, password);
        assertThat(session.statusCode()).isEqualTo(200);
        assertThat(session.body()).contains(email, "TRAVELER").doesNotContain("ADMINISTRATOR");
        assertThat(get("/api/trips", cookie(session)).body()).isEqualTo("[]");
    }

    @Test
    void duplicateRegistrationPreservesTheOriginalAccount() throws Exception {
        String email = "duplicate@example.test";
        String original = UUID.randomUUID().toString();
        String replacement = UUID.randomUUID().toString();
        assertThat(register(email, original, null).statusCode()).isEqualTo(201);

        var duplicate = register(" DUPLICATE@EXAMPLE.TEST ", replacement, null);
        assertThat(duplicate.statusCode()).isEqualTo(409);
        assertThat(duplicate.body()).contains("EMAIL_ALREADY_REGISTERED", "email");
        assertThat(signIn(email, original).statusCode()).isEqualTo(200);
        assertThat(signIn(email, replacement).statusCode()).isEqualTo(401);

        assertThat(register(ADMIN_EMAIL, replacement, null).statusCode()).isEqualTo(409);
        assertThat(signIn(ADMIN_EMAIL, ADMIN_PASSWORD).body()).contains("ADMINISTRATOR");
    }

    @Test
    void concurrentRegistrationCreatesOneAccount() throws Exception {
        String email = "concurrent@example.test";
        String firstPassword = UUID.randomUUID().toString();
        String secondPassword = UUID.randomUUID().toString();
        var first = client.sendAsync(registrationRequest(email, firstPassword, null), HttpResponse.BodyHandlers.ofString());
        var second = client.sendAsync(registrationRequest(email, secondPassword, null), HttpResponse.BodyHandlers.ofString());
        int firstStatus = first.get().statusCode();
        int secondStatus = second.get().statusCode();

        assertThat(new int[] {firstStatus, secondStatus}).containsExactlyInAnyOrder(201, 409);
        assertThat(signIn(email, firstPassword).statusCode()).isEqualTo(firstStatus == 201 ? 200 : 401);
        assertThat(signIn(email, secondPassword).statusCode()).isEqualTo(secondStatus == 201 ? 200 : 401);
    }

    @Test
    void registrationValidatesInputAndRequiresAnAnonymousMarkedRequest() throws Exception {
        var unmarked = send(request("/api/accounts").header("Content-Type", "application/json")
                .POST(BodyPublishers.ofString(credentials("unmarked@example.test", TRAVELER_PASSWORD))).build());
        assertThat(unmarked.statusCode()).isEqualTo(403);
        assertThat(unmarked.body()).contains("REQUEST_REJECTED");

        var invalidEmail = register("invalid-email", TRAVELER_PASSWORD, null);
        assertThat(invalidEmail.statusCode()).isEqualTo(400);
        assertThat(invalidEmail.body()).contains("INVALID_INPUT", "email");
        var invalidPassword = register("invalid-password@example.test", "   ", null);
        assertThat(invalidPassword.statusCode()).isEqualTo(400);
        assertThat(invalidPassword.body()).contains("INVALID_INPUT", "password");

        String traveler = cookie(signIn(TRAVELER_EMAIL, TRAVELER_PASSWORD));
        String email = "already-signed-in@example.test";
        var signedIn = register(email, TRAVELER_PASSWORD, traveler);
        assertThat(signedIn.statusCode()).isEqualTo(409);
        assertThat(signedIn.body()).contains("ALREADY_SIGNED_IN");
        assertThat(signIn(email, TRAVELER_PASSWORD).statusCode()).isEqualTo(401);
    }

    @Test
    void registrationDoesNotGrantARequestedAdministratorRole() throws Exception {
        String email = "register-role@example.test";
        String password = UUID.randomUUID().toString();
        String body = """
                {"email":"%s","password":"%s","role":"ADMINISTRATOR"}
                """.formatted(email, password);
        var response = send(request("/api/accounts").header("Content-Type", "application/json")
                .header("X-TravelMate-Request", "1").POST(BodyPublishers.ofString(body)).build());

        assertThat(response.statusCode()).isEqualTo(201);
        assertThat(signIn(email, password).body()).contains("TRAVELER").doesNotContain("ADMINISTRATOR");
    }

    private HttpResponse<String> register(String email, String password, String sessionCookie) throws Exception {
        return send(registrationRequest(email, password, sessionCookie));
    }

    private HttpRequest registrationRequest(String email, String password, String sessionCookie) {
        var request = request("/api/accounts").header("Content-Type", "application/json")
                .header("X-TravelMate-Request", "1");
        if (sessionCookie != null) {
            request.header("Cookie", sessionCookie);
        }
        return request.POST(BodyPublishers.ofString(credentials(email, password))).build();
    }

    private HttpResponse<String> signIn(String email, String password) throws Exception {
        return send(request("/api/session").header("Content-Type", "application/json")
                .header("X-TravelMate-Request", "1")
                .POST(BodyPublishers.ofString(credentials(email, password))).build());
    }

    private String credentials(String email, String password) {
        return """
                {"email":"%s","password":"%s"}
                """.formatted(email, password);
    }

    private HttpResponse<String> get(String path, String cookie) throws Exception {
        var request = request(path);
        if (cookie != null) {
            request.header("Cookie", cookie);
        }
        return send(request.GET().build());
    }

    private HttpRequest.Builder request(String path) {
        return HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + path))
                .timeout(Duration.ofSeconds(10));
    }

    private HttpResponse<String> send(HttpRequest request) throws Exception {
        return client.send(request, HttpResponse.BodyHandlers.ofString());
    }

    private String cookie(HttpResponse<String> response) {
        assertThat(response.statusCode()).isEqualTo(200);
        return response.headers().firstValue("Set-Cookie").orElseThrow().split(";", 2)[0];
    }

    @TestConfiguration
    static class ClockConfiguration {
        @Bean
        @Primary
        TestClock testClock() {
            return new TestClock();
        }
    }

    static final class TestClock extends Clock {
        private final AtomicReference<Instant> now = new AtomicReference<>(START);

        void set(Instant instant) {
            now.set(instant);
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return Clock.fixed(instant(), zone);
        }

        @Override
        public Instant instant() {
            return now.get();
        }
    }
}
