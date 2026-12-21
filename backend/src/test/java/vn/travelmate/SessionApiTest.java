package vn.travelmate;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpResponse;
import java.nio.file.Path;
import java.sql.DriverManager;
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
    void onlyAdministratorCanUpdateTheCatalog() throws Exception {
        var traveler = cookie(signIn(TRAVELER_EMAIL, TRAVELER_PASSWORD));
        var admin = cookie(signIn(ADMIN_EMAIL, ADMIN_PASSWORD));
        String path = "/api/attractions/museum";
        String update = """
                {"name":"Updated museum","interest":"Culture","visitMinutes":75,"estimatedCostVnd":0}
                """;
        var original = get("/api/attractions", null).body();

        var rejected = put(path, traveler, update);
        assertThat(rejected.statusCode()).isEqualTo(403);
        assertThat(rejected.body()).contains("FORBIDDEN");
        assertThat(get("/api/attractions", null).body()).isEqualTo(original);

        var saved = put(path, admin, update);
        assertThat(saved.statusCode()).isEqualTo(200);
        assertThat(saved.body()).contains("Updated museum");
        assertThat(get("/api/attractions", null).body()).contains("Updated museum");
    }

    @Test
    void ownerCanUpdateAndReopenASavedTrip() throws Exception {
        try (var connection = DriverManager.getConnection("jdbc:sqlite:" + directory.resolve("session-test.sqlite3"));
             var statement = connection.prepareStatement("""
                     INSERT INTO saved_trips (id, owner_email, title, trip_date, itinerary)
                     VALUES (2, ?, 'Original trip', '2027-06-05', 'Morning itinerary')
                     """)) {
            statement.setString(1, TRAVELER_EMAIL);
            statement.executeUpdate();
        }
        String owner = cookie(signIn(TRAVELER_EMAIL, TRAVELER_PASSWORD));
        String path = "/api/trips/2";

        var original = get(path, owner);
        assertThat(original.statusCode()).isEqualTo(200);
        assertThat(original.body()).contains("Original trip", "Morning itinerary");

        var saved = put(path, owner, """
                {"title":"Updated trip","date":"2027-06-06","itinerary":"Afternoon itinerary"}
                """);
        assertThat(saved.statusCode()).isEqualTo(200);
        assertThat(saved.body()).contains("Updated trip", "2027-06-06", "Afternoon itinerary");

        String newSession = cookie(signIn(TRAVELER_EMAIL, TRAVELER_PASSWORD));
        var reopened = get(path, newSession);
        assertThat(reopened.statusCode()).isEqualTo(200);
        assertThat(reopened.body()).isEqualTo(saved.body());
        assertThat(reopened.headers().firstValue("Cache-Control")).contains("no-store");
        assertThat(get("/api/trips", newSession).body()).contains("Updated trip");
    }

    private HttpResponse<String> put(String path, String cookie, String json) throws Exception {
        var request = request(path).header("Content-Type", "application/json").header("X-TravelMate-Request", "1");
        if (cookie != null) {
            request.header("Cookie", cookie);
        }
        return send(request.PUT(BodyPublishers.ofString(json)).build());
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
