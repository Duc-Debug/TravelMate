package vn.travelmate;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpResponse;
import java.nio.file.Path;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import tools.jackson.databind.ObjectMapper;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class ScheduleDataApiTest {
    private static final String TRAVELER_EMAIL = "traveler@example.test";
    private static final String TRAVELER_PASSWORD = UUID.randomUUID().toString();
    private static final String ADMIN_EMAIL = "admin@example.test";
    private static final String ADMIN_PASSWORD = UUID.randomUUID().toString();

    @TempDir
    static Path directory;

    @LocalServerPort
    private int port;

    private final HttpClient client = HttpClient.newHttpClient();
    private final ObjectMapper mapper = new ObjectMapper();

    @DynamicPropertySource
    static void configure(DynamicPropertyRegistry registry) {
        registry.add("travelmate.sqlite.path", () -> directory.resolve("schedule-test.sqlite3").toString());
        registry.add("travelmate.demo.enabled", () -> "true");
        registry.add("travelmate.demo.traveler-password", () -> TRAVELER_PASSWORD);
        registry.add("travelmate.demo.administrator-password", () -> ADMIN_PASSWORD);
    }

    @Test
    void savesAndReadsSplitOpeningWindowsAndClosedDays() throws Exception {
        var admin = signInCookie(ADMIN_EMAIL, ADMIN_PASSWORD);
        var traveler = signInCookie(TRAVELER_EMAIL, TRAVELER_PASSWORD);
        String payload = """
                {
                  "days": [
                    {"dayOfWeek": "MONDAY", "closed": true, "windows": []},
                    {"dayOfWeek": "TUESDAY", "closed": false, "windows": [
                      {"openTime": "13:00", "closeTime": "17:00"},
                      {"openTime": "08:00", "closeTime": "11:00"}
                    ]}
                  ]
                }
                """;

        assertThat(write("PUT", "/api/attractions/museum/opening-hours", null, payload).statusCode()).isEqualTo(401);
        assertThat(write("PUT", "/api/attractions/museum/opening-hours", traveler, payload).statusCode()).isEqualTo(403);

        var saved = write("PUT", "/api/attractions/museum/opening-hours", admin, payload);
        assertThat(saved.statusCode()).isEqualTo(200);

        var loaded = get("/api/attractions/museum/opening-hours");
        assertThat(loaded.statusCode()).isEqualTo(200);
        var days = mapper.readTree(loaded.body());
        assertThat(days).hasSize(7);
        assertThat(days.get(0).get("dayOfWeek").asString()).isEqualTo("MONDAY");
        assertThat(days.get(0).get("closed").asBoolean()).isTrue();
        assertThat(days.get(0).get("windows")).isEmpty();
        assertThat(days.get(1).get("dayOfWeek").asString()).isEqualTo("TUESDAY");
        assertThat(days.get(1).get("closed").asBoolean()).isFalse();
        assertThat(days.get(1).get("windows")).hasSize(2);
        assertThat(days.get(1).get("windows").get(0).get("openTime").asString()).isEqualTo("08:00");
        assertThat(days.get(1).get("windows").get(1).get("openTime").asString()).isEqualTo("13:00");
    }

    @Test
    void rejectsOverlappingReversedHoursAndNegativeTravelLegs() throws Exception {
        var admin = signInCookie(ADMIN_EMAIL, ADMIN_PASSWORD);
        var overlapping = write("PUT", "/api/attractions/museum/opening-hours", admin, """
                {
                  "days": [
                    {"dayOfWeek": "WEDNESDAY", "closed": false, "windows": [
                      {"openTime": "08:00", "closeTime": "11:00"},
                      {"openTime": "10:00", "closeTime": "12:00"}
                    ]}
                  ]
                }
                """);
        assertThat(overlapping.statusCode()).isEqualTo(400);
        assertThat(mapper.readTree(overlapping.body()).path("fields").has("windows")).isTrue();

        var reversed = write("PUT", "/api/attractions/museum/opening-hours", admin, """
                {
                  "days": [
                    {"dayOfWeek": "THURSDAY", "closed": false, "windows": [
                      {"openTime": "17:00", "closeTime": "15:00"}
                    ]}
                  ]
                }
                """);
        assertThat(reversed.statusCode()).isEqualTo(400);
        assertThat(mapper.readTree(reversed.body()).path("fields").has("windows")).isTrue();

        var negativeLeg = write("PUT", "/api/cities/danang/travel-legs", admin, """
                {
                  "legs": [
                    {"fromKind": "ATTRACTION", "fromId": "museum", "toAttractionId": "market", "minutes": -1}
                  ]
                }
                """);
        assertThat(negativeLeg.statusCode()).isEqualTo(400);
        assertThat(mapper.readTree(negativeLeg.body()).path("fields").has("minutes")).isTrue();
    }

    @Test
    void distinguishesZeroMinuteDirectionalLegsFromMissingLegs() throws Exception {
        var admin = signInCookie(ADMIN_EMAIL, ADMIN_PASSWORD);
        var traveler = signInCookie(TRAVELER_EMAIL, TRAVELER_PASSWORD);

        String startPointPayload = """
                {"name": "Sân bay Đà Nẵng"}
                """;
        assertThat(write("POST", "/api/cities/danang/start-points", traveler, startPointPayload).statusCode())
                .isEqualTo(403);
        var createdStartPoint = write("POST", "/api/cities/danang/start-points", admin, startPointPayload);
        assertThat(createdStartPoint.statusCode()).isEqualTo(201);
        String airportId = mapper.readTree(createdStartPoint.body()).get("id").asString();

        var saved = write("PUT", "/api/cities/danang/travel-legs", admin, """
                {
                  "legs": [
                    {"fromKind": "START_POINT", "fromId": "%s", "toAttractionId": "museum", "minutes": 15},
                    {"fromKind": "ATTRACTION", "fromId": "market", "toAttractionId": "museum", "minutes": 0}
                  ]
                }
                """.formatted(airportId));
        assertThat(saved.statusCode()).isEqualTo(200);

        var loaded = get("/api/cities/danang/travel-legs");
        assertThat(loaded.statusCode()).isEqualTo(200);
        var body = mapper.readTree(loaded.body());
        assertThat(body.get("legs")).hasSize(2);
        assertThat(body.get("legs").get(1).get("fromId").asString()).isEqualTo("market");
        assertThat(body.get("legs").get(1).get("toAttractionId").asString()).isEqualTo("museum");
        assertThat(body.get("legs").get(1).get("minutes").asInt()).isZero();

        var missing = body.get("missingLegs");
        boolean hasMarketToMuseumMissing = false;
        boolean hasMuseumToMarketMissing = false;
        for (var item : missing) {
            if ("ATTRACTION".equals(item.get("fromKind").asString())
                    && "market".equals(item.get("fromId").asString())
                    && "museum".equals(item.get("toAttractionId").asString())) {
                hasMarketToMuseumMissing = true;
            }
            if ("ATTRACTION".equals(item.get("fromKind").asString())
                    && "museum".equals(item.get("fromId").asString())
                    && "market".equals(item.get("toAttractionId").asString())) {
                hasMuseumToMarketMissing = true;
            }
        }
        assertThat(hasMarketToMuseumMissing).isFalse();
        assertThat(hasMuseumToMarketMissing).isTrue();
    }

    private String signInCookie(String email, String password) throws Exception {
        var response = write("POST", "/api/session", null, """
                {"email": "%s", "password": "%s"}
                """.formatted(email, password));
        assertThat(response.statusCode()).isEqualTo(200);
        return response.headers().firstValue("Set-Cookie").orElseThrow().split(";", 2)[0];
    }

    private HttpResponse<String> get(String path) throws Exception {
        return client.send(HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
                .GET().build(), HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<String> write(String method, String path, String cookie, String json) throws Exception {
        var builder = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
                .header("Content-Type", "application/json")
                .header("X-TravelMate-Request", "1");
        if (cookie != null) {
            builder.header("Cookie", cookie);
        }
        return client.send(builder.method(method, BodyPublishers.ofString(json)).build(),
                HttpResponse.BodyHandlers.ofString());
    }
}
