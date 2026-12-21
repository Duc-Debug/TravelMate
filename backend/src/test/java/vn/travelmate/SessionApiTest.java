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
    void ownerCanRenameAndReopenTrip() throws Exception {
        var owner = cookie(signIn(TRAVELER_EMAIL, TRAVELER_PASSWORD));
        var path = "/api/trips/1";
        var original = get(path, owner);
        assertThat(original.statusCode()).isEqualTo(200);
        assertThat(original.body()).contains("Một ngày ở Đà Nẵng");
        assertThat(patch(path, owner, "{\"title\":\"  \"}").statusCode()).isEqualTo(400);
        assertThat(get(path, owner).body()).isEqualTo(original.body());
        try {
            var updated = patch(path, owner, "{\"title\":\"Chuyến đi mới\"}");
            assertThat(updated.statusCode()).isEqualTo(200);
            assertThat(updated.body()).contains("Chuyến đi mới", "Bảo tàng Điêu khắc Chăm");
            var reopened = cookie(signIn(TRAVELER_EMAIL, TRAVELER_PASSWORD));
            assertThat(get(path, reopened).body()).isEqualTo(updated.body());
            assertThat(get("/api/trips", reopened).body()).contains("Chuyến đi mới");
        } finally {
            assertThat(patch(path, owner, "{\"title\":\"Một ngày ở Đà Nẵng\"}").statusCode()).isEqualTo(200);
        }
    }

    @Test
    void neitherSecondTravelerNorAdminCanReadOrChangeAnotherOwnersTrip() throws Exception {
        var owner = cookie(signIn(TRAVELER_EMAIL, TRAVELER_PASSWORD));
        var path = "/api/trips/1";
        var original = get(path, owner).body();
        var second = cookie(signIn("traveler-b@example.test", TRAVELER_PASSWORD));
        var admin = cookie(signIn(ADMIN_EMAIL, ADMIN_PASSWORD));
        for (var other : new String[] {second, admin}) {
            assertThat(get("/api/trips", other).body()).isEqualTo("[]");
            var missing = get("/api/trips/999", other);
            assertThat(missing.statusCode()).isEqualTo(404);
            var read = get(path, other);
            assertThat(read.statusCode()).isEqualTo(404);
            assertThat(read.body()).isEqualTo(missing.body()).doesNotContain("Đà Nẵng", "itinerary");
            var write = patch(path, other, "{\"title\":\"Khác\"}");
            assertThat(write.statusCode()).isEqualTo(404);
            assertThat(write.body()).isEqualTo(missing.body());
            assertThat(get(path, owner).body()).isEqualTo(original);
        }
    }

    @Test
    void onlyAdminCanRenameAttraction() throws Exception {
        var traveler = cookie(signIn(TRAVELER_EMAIL, TRAVELER_PASSWORD));
        var admin = cookie(signIn(ADMIN_EMAIL, ADMIN_PASSWORD));
        var path = "/api/attractions/market";
        var body = "{\"name\":\"Chợ mới\"}";
        var original = get("/api/attractions", null).body();
        assertThat(patch(path, traveler, body).statusCode()).isEqualTo(403);
        assertThat(get("/api/attractions", null).body()).isEqualTo(original);
        assertThat(patch(path, admin, "{}").statusCode()).isEqualTo(400);
        assertThat(send(request(path).header("Cookie", admin).header("Content-Type", "application/json")
                .method("PATCH", BodyPublishers.ofString(body)).build()).statusCode()).isEqualTo(403);
        try {
            assertThat(patch(path, admin, body).statusCode()).isEqualTo(200);
            assertThat(get("/api/attractions", null).body()).contains("Chợ mới");
        } finally {
            assertThat(patch(path, admin, "{\"name\":\"Chợ Cồn\"}").statusCode()).isEqualTo(200);
        }
    }

    @Test
    void privateDetailAndWritesRequireLiveSession() throws Exception {
        var expired = cookie(signIn(TRAVELER_EMAIL, TRAVELER_PASSWORD));
        clock.set(START.plusSeconds(1800));
        for (var session : new String[] {null, expired}) {
            var path = "/api/trips/1";
            var detail = get(path, session);
            assertThat(detail.statusCode()).isEqualTo(401);
            assertThat(detail.body()).contains("SIGN_IN_REQUIRED").doesNotContain("Đà Nẵng", "itinerary");
            assertThat(patch(path, session, "{\"title\":\"Khác\"}").statusCode()).isEqualTo(401);
            assertThat(patch("/api/attractions/market", session, "{\"name\":\"Khác\"}").statusCode()).isEqualTo(401);
        }
    }

    private HttpResponse<String> patch(String path, String cookie, String body) throws Exception {
        var builder = request(path).header("Content-Type", "application/json").header("X-TravelMate-Request", "1");
        if (cookie != null) {
            builder.header("Cookie", cookie);
        }
        return send(builder.method("PATCH", BodyPublishers.ofString(body)).build());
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
