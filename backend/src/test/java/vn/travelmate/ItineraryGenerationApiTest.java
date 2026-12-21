package vn.travelmate;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import tools.jackson.databind.ObjectMapper;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class ItineraryGenerationApiTest {
    private static final String SC01 = """
            {"trip":{"startPointId":"origin","budgetVnd":100000,"days":[{"date":"2027-06-07","start":"08:00","end":"17:00"}]},
             "attractions":[{"id":"A","active":true,"feeVnd":50000,"visitMinutes":120,"openingWindowsByDate":{"2027-06-07":[["09:00","17:00"]]}},
                            {"id":"B","active":true,"feeVnd":40000,"visitMinutes":60,"openingWindowsByDate":{"2027-06-07":[["08:00","10:00"]]}}],
             "travelLegs":[{"from":"origin","to":"A","minutes":15},{"from":"origin","to":"B","minutes":15},
                           {"from":"A","to":"B","minutes":15},{"from":"B","to":"A","minutes":15}]}
            """;
    @TempDir
    static Path directory;
    @LocalServerPort
    int port;
    private final ObjectMapper json = new ObjectMapper();

    @DynamicPropertySource
    static void configuration(DynamicPropertyRegistry registry) {
        registry.add("travelmate.sqlite.path", () -> directory.resolve("generation.sqlite3").toString());
        registry.add("travelmate.demo.enabled", () -> "true");
        registry.add("travelmate.demo.traveler-password", () -> "demo-traveler-password");
        registry.add("travelmate.demo.administrator-password", () -> "demo-administrator-password");
    }

    @Test
    void generatesSc01AndPassesTheExistingChecker() throws Exception {
        var response = post("/api/itineraries/generate", "{\"fixture\":" + SC01 + ",\"rankedAttractionIds\":[\"A\",\"B\"]}", null);
        assertThat(response.statusCode()).isEqualTo(200);
        var result = json.readTree(response.body());
        assertThat(result.get("feasible").asBoolean()).isTrue();
        assertThat(result.get("canConfirm").asBoolean()).isTrue();
        var visits = result.get("days").get(0).get("visits");
        assertThat(visits.get(0).get("attractionId").asString()).isEqualTo("B");
        assertThat(visits.get(1).get("attractionId").asString()).isEqualTo("A");
        assertThat(result.get("totalFeeVnd").asLong()).isEqualTo(90000);
        var checked = post("/api/itineraries/check", "{\"fixture\":" + SC01 + ",\"plan\":[{\"date\":\"2027-06-07\",\"attractionIds\":[\"B\",\"A\"]}]}", null);
        assertThat(checked.body()).isEqualTo("{\"violations\":[]}");
        var append = post("/api/itineraries/check", "{\"fixture\":" + SC01 + ",\"plan\":[{\"date\":\"2027-06-07\",\"attractionIds\":[\"A\",\"B\"]}]}", null);
        assertThat(append.body()).contains("OPENING_HOURS");
    }

    @Test
    void cannotConfirmAnEmptyPlanAndRejectsUnknownRankedIds() throws Exception {
        var response = post("/api/itineraries/generate", "{\"fixture\":" + SC01 + ",\"rankedAttractionIds\":[]}", null);
        assertThat(response.statusCode()).isEqualTo(200);
        var result = json.readTree(response.body());
        assertThat(result.get("feasible").asBoolean()).isFalse();
        assertThat(result.get("canConfirm").asBoolean()).isFalse();
        assertThat(result.get("days").get(0).get("visits").size()).isZero();
        var invalid = post("/api/itineraries/generate", "{\"fixture\":" + SC01 + ",\"rankedAttractionIds\":[\"unknown\"]}", null);
        assertThat(invalid.statusCode()).isEqualTo(400);
        assertThat(invalid.body()).contains("INVALID_INPUT");
    }

    @Test
    void generatesFromSavedRequirementsAndRestrictsAccessToTheOwner() throws Exception {
        var adminSignIn = post("/api/session", "{\"email\":\"admin@example.test\",\"password\":\"demo-administrator-password\"}", null);
        var admin = adminSignIn.headers().firstValue("Set-Cookie").orElseThrow().split(";", 2)[0];
        var startPoint = post("/api/cities/danang/start-points", "{\"name\":\"Điểm xuất phát kiểm thử\"}", admin);
        assertThat(startPoint.statusCode()).isEqualTo(201);
        var origin = json.readTree(startPoint.body()).get("id").asString();
        assertThat(write("PUT", "/api/attractions/museum/opening-hours", """
                {"days":[{"dayOfWeek":"MONDAY","closed":false,"windows":[{"openTime":"09:00","closeTime":"12:00"}]}]}
                """, admin).statusCode()).isEqualTo(200);
        assertThat(write("PUT", "/api/cities/danang/travel-legs", """
                {"legs":[{"fromKind":"START_POINT","fromId":"%s","toAttractionId":"museum","minutes":20}]}
                """.formatted(origin), admin).statusCode()).isEqualTo(200);
        var signedIn = post("/api/session", "{\"email\":\"traveler@example.test\",\"password\":\"demo-traveler-password\"}", null);
        var owner = signedIn.headers().firstValue("Set-Cookie").orElseThrow().split(";", 2)[0];
        var created = post("/api/trip-requirements", """
                {"cityId":"danang","startDate":"2027-06-07","endDate":"2027-06-07","budgetVnd":50000,
                 "interests":{"culture":5},"days":[{"date":"2027-06-07","departurePointId":"%s","startTime":"08:00","endTime":"12:00"}]}
                """.formatted(origin), owner);
        assertThat(created.statusCode()).isEqualTo(201);
        var path = created.headers().firstValue("Location").orElseThrow() + "/itinerary/generate";
        var response = post(path, "", owner);
        assertThat(response.statusCode()).isEqualTo(200);
        var result = json.readTree(response.body());
        assertThat(result.get("canConfirm").asBoolean()).isTrue();
        assertThat(result.get("days").get(0).get("startPointId").asString()).isEqualTo(origin);
        var visits = result.get("days").get(0).get("visits");
        assertThat(visits.size()).isEqualTo(1);
        assertThat(visits.get(0).get("attractionId").asString()).isEqualTo("museum");
        assertThat(visits.get(0).get("start").asString()).isEqualTo("09:00");
        assertThat(visits.get(0).get("waitingMinutes").asInt()).isEqualTo(40);
        assertThat(result.get("violations").size()).isZero();
        assertThat(result.get("totalFeeVnd").asLong()).isLessThanOrEqualTo(50000);
        assertThat(post(path, "", null).statusCode()).isEqualTo(401);
        var registered = post("/api/accounts", "{\"email\":\"other@example.test\",\"password\":\"other-password\"}", null);
        assertThat(registered.statusCode()).isEqualTo(201);
        var otherSignIn = post("/api/session", "{\"email\":\"other@example.test\",\"password\":\"other-password\"}", null);
        var other = otherSignIn.headers().firstValue("Set-Cookie").orElseThrow().split(";", 2)[0];
        assertThat(post(path, "", other).statusCode()).isEqualTo(404);
        assertThat(write("PUT", "/api/attractions/museum/opening-hours", """
                {"days":[{"dayOfWeek":"MONDAY","closed":true,"windows":[]}]}
                """, admin).statusCode()).isEqualTo(200);
        var closed = json.readTree(post(path, "", owner).body());
        assertThat(closed.get("canConfirm").asBoolean()).isFalse();
        assertThat(closed.get("days").get(0).get("visits").size()).isZero();
    }

    private HttpResponse<String> post(String path, String body, String cookie) throws Exception {
        return write("POST", path, body, cookie);
    }

    private HttpResponse<String> write(String method, String path, String body, String cookie) throws Exception {
        var request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
                .header("Content-Type", "application/json").header("X-TravelMate-Request", "1");
        if (cookie != null) request.header("Cookie", cookie);
        try (var client = HttpClient.newHttpClient()) {
            return client.send(request.method(method, HttpRequest.BodyPublishers.ofString(body)).build(), HttpResponse.BodyHandlers.ofString());
        }
    }
}
