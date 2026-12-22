package vn.travelmate;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpResponse;
import java.nio.file.Path;
import java.time.Duration;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import tools.jackson.databind.ObjectMapper;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class TripLifecycleIntegrationTest {
    private static final String TRAVELER_EMAIL = "traveler@example.test";
    private static final String ADMIN_EMAIL = "admin@example.test";
    private static final String TRAVELER_PASSWORD = UUID.randomUUID().toString();
    private static final String ADMIN_PASSWORD = UUID.randomUUID().toString();
    private static final ObjectMapper JSON = new ObjectMapper();

    @TempDir
    static Path directory;

    @LocalServerPort
    private int port;

    private final HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();

    @DynamicPropertySource
    static void configuration(DynamicPropertyRegistry registry) {
        registry.add("travelmate.sqlite.path", () -> directory.resolve("lifecycle-test.sqlite3").toString());
        registry.add("travelmate.demo.enabled", () -> "true");
        registry.add("travelmate.demo.traveler-password", () -> TRAVELER_PASSWORD);
        registry.add("travelmate.demo.administrator-password", () -> ADMIN_PASSWORD);
    }

    @Test
    void createsGeneratesEditsConfirmsAndReopensTwoDays() throws Exception {
        var admin = signIn(ADMIN_EMAIL, ADMIN_PASSWORD);
        var owner = signIn(TRAVELER_EMAIL, TRAVELER_PASSWORD);
        var hours = """
                {"days":[
                  {"dayOfWeek":"TUESDAY","closed":false,"windows":[{"openTime":"09:00","closeTime":"17:00"}]},
                  {"dayOfWeek":"WEDNESDAY","closed":false,"windows":[{"openTime":"09:00","closeTime":"17:00"}]},
                  {"dayOfWeek":"THURSDAY","closed":false,"windows":[{"openTime":"09:00","closeTime":"17:00"}]}
                ]}
                """;
        assertThat(put("/api/attractions/museum/opening-hours", hours, admin).statusCode()).isEqualTo(200);
        assertThat(put("/api/cities/danang/travel-legs", """
                {"legs":[{"fromKind":"START_POINT","fromId":"danang-station","toAttractionId":"museum","minutes":15}]}
                """, admin).statusCode()).isEqualTo(200);
        var created = post("/api/trip-requirements", """
                {"cityId":"danang","startDate":"2027-06-01","endDate":"2027-06-02","budgetVnd":500000,
                 "interests":{"culture":5},"days":[
                  {"date":"2027-06-01","departurePointId":"danang-station","startTime":"08:00","endTime":"17:00"},
                  {"date":"2027-06-02","departurePointId":"danang-station","startTime":"08:00","endTime":"17:00"}]}
                """, owner);
        assertThat(created.statusCode()).as(created.body()).isEqualTo(201);
        var id = JSON.readTree(created.body()).get("id").asLong();
        var details = JSON.readTree(get("/api/trip-requirements/" + id, owner).body());
        var path = "/api/trips/" + details.get("itineraryId").asLong() + "/itinerary";
        var draft = JSON.readTree(get(path, owner).body());
        var generation = post("/api/itineraries/generate", """
                {"fixture":{"trip":{"budgetVnd":500000,"days":%s},"attractions":%s,"travelLegs":%s},
                 "rankedAttractionIds":["museum"]}
                """.formatted(draft.get("days"), draft.get("attractions"), draft.get("travelLegs")), owner);
        assertThat(generation.statusCode()).as(generation.body()).isEqualTo(200);
        var visit = JSON.readTree(generation.body()).get("days").get(0).get("visits").get(0);
        assertThat(visit.get("attractionId").asString()).isEqualTo("museum");
        var plan = """
                [{"date":"2027-06-01","visits":[]},
                 {"date":"2027-06-02","visits":[{"attractionId":"%s","start":"10:00"}]}]
                """.formatted(visit.get("attractionId").asString());
        var saved = put(path, editBody(draft.get("revision").asLong(), plan), owner);
        assertThat(saved.statusCode()).as(saved.body()).isEqualTo(200);
        assertThat(JSON.readTree(saved.body()).get("violations")).isEmpty();
        var confirmation = post(path + "/confirm", "{\"revision\":" + JSON.readTree(saved.body()).get("revision") + "}", owner);
        assertThat(confirmation.statusCode()).as(confirmation.body()).isEqualTo(200);
        var reopened = JSON.readTree(get(path, owner).body());
        assertThat(reopened.get("status").asString()).isEqualTo("CONFIRMED");
        assertThat(reopened.get("plan")).isEqualTo(JSON.readTree(plan));
        assertThat(get(path, admin).statusCode()).isEqualTo(404);
        verifyClosure(path, owner, admin, plan, reopened.get("revision").asLong());
    }

    private String editBody(long revision, String plan) {
        return "{\"revision\":" + revision + ",\"plan\":" + plan + "}";
    }

    private void verifyClosure(String path, String owner, String admin, String plan, long revision) throws Exception {
        var endpoint = "/api/attractions/museum/closures";
        var body = """
                {"date":"2027-06-02","closed":true}
                """;
        assertThat(put(endpoint, body, null).statusCode()).isEqualTo(401);
        assertThat(put(endpoint, body, owner).statusCode()).isEqualTo(403);
        assertThat(put(endpoint, body, admin).statusCode()).isEqualTo(200);
        assertThat(put(endpoint, body, admin).body()).isEqualTo("[\"2027-06-02\"]");
        assertThat(put(endpoint, "{}", admin).statusCode()).isEqualTo(400);
        assertThat(put("/api/attractions/absent/closures", body, admin).statusCode()).isEqualTo(404);
        var check = post(path + "/check", editBody(revision, plan), owner);
        assertThat(JSON.readTree(check.body()).get("violations")).hasSize(1);
        assertThat(check.body()).contains("OPENING_HOURS", "museum", "2027-06-02");
        var old = JSON.readTree(get(path, owner).body());
        var generated = post("/api/itineraries/generate", """
                {"fixture":{"trip":{"budgetVnd":500000,"days":[%s]},"attractions":%s,"travelLegs":%s},
                 "rankedAttractionIds":["museum"]}
                """.formatted(old.get("days").get(1), old.get("attractions"), old.get("travelLegs")), owner);
        assertThat(generated.statusCode()).as(generated.body()).isEqualTo(200);
        assertThat(JSON.readTree(generated.body()).get("days").get(0).get("visits")).isEmpty();
        assertThat(old.get("plan")).isEqualTo(JSON.readTree(plan));
        assertThat(old.get("revision").asLong()).isEqualTo(revision);
        assertThat(put(endpoint, body.replace("true", "false"), admin).statusCode()).isEqualTo(200);
        assertThat(get(endpoint, admin).body()).isEqualTo("[]");
        var restored = post(path + "/check", editBody(revision, plan), owner);
        assertThat(JSON.readTree(restored.body()).get("violations")).isEmpty();
    }

    private String signIn(String email, String password) throws Exception {
        var response = post("/api/session",
                "{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}", null);
        assertThat(response.statusCode()).isEqualTo(200);
        return response.headers().firstValue("Set-Cookie").orElseThrow().split(";", 2)[0];
    }

    private HttpResponse<String> get(String path, String cookie) throws Exception {
        var builder = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path)).GET();
        if (cookie != null) builder.header("Cookie", cookie);
        return client.send(builder.build(), HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<String> post(String path, String body, String cookie) throws Exception {
        var builder = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
                .header("Content-Type", "application/json")
                .header("X-TravelMate-Request", "1")
                .POST(BodyPublishers.ofString(body));
        if (cookie != null) builder.header("Cookie", cookie);
        return client.send(builder.build(), HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<String> put(String path, String body, String cookie) throws Exception {
        var builder = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
                .header("Content-Type", "application/json")
                .header("X-TravelMate-Request", "1")
                .PUT(BodyPublishers.ofString(body));
        if (cookie != null) builder.header("Cookie", cookie);
        return client.send(builder.build(), HttpResponse.BodyHandlers.ofString());
    }
}
