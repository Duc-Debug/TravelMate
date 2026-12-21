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
    void initializesTheCatalogInSqliteAndServesTheSeededAttractions() throws Exception {
        try (var connection = DriverManager.getConnection("jdbc:sqlite:" + directory.resolve("session-test.sqlite3"));
             var statement = connection.createStatement()) {
            try (var cities = statement.executeQuery("SELECT id, name FROM cities")) {
                assertThat(cities.next()).isTrue();
                assertThat(cities.getString("id")).isEqualTo("da-nang");
                assertThat(cities.getString("name")).isEqualTo("Đà Nẵng");
            }
            try (var attractions = statement.executeQuery("""
                    SELECT COUNT(*) AS total FROM attractions WHERE city_id = 'da-nang'
                    """)) {
                assertThat(attractions.next()).isTrue();
                assertThat(attractions.getInt("total")).isEqualTo(3);
            }
            try (var legs = statement.executeQuery("""
                    SELECT travel_minutes FROM travel_legs
                    WHERE from_attraction_id = 'museum' AND to_attraction_id = 'market'
                    """)) {
                assertThat(legs.next()).isTrue();
                assertThat(legs.getInt("travel_minutes")).isEqualTo(10);
            }
        }

        var response = get("/api/attractions", null);
        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.body()).contains("Bảo tàng Đà Nẵng", "Chợ Cồn", "Bãi biển Mỹ Khê");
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
