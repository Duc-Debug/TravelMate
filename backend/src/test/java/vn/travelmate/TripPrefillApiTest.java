package vn.travelmate;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import tools.jackson.databind.ObjectMapper;
import vn.travelmate.application.exception.AiPrefillException;
import vn.travelmate.application.exception.AiPrefillException.Reason;
import vn.travelmate.application.port.out.TripRequirementsExtractor;
import vn.travelmate.domain.model.ExtractedTripRequirements;
import vn.travelmate.domain.model.ExtractedTripRequirements.ExtractedInterest;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class TripPrefillApiTest {
    @TempDir
    static Path directory;
    @LocalServerPort
    int port;
    private final ObjectMapper json = new ObjectMapper();
    private static final String PATH = "/api/trip-requirements/prefill";

    @DynamicPropertySource
    static void configuration(DynamicPropertyRegistry registry) {
        registry.add("travelmate.sqlite.path", () -> directory.resolve("prefill.sqlite3").toString());
        registry.add("travelmate.demo.enabled", () -> "true");
        registry.add("travelmate.demo.traveler-password", () -> "prefill-test-traveler");
        registry.add("travelmate.demo.administrator-password", () -> "prefill-test-admin");
    }

    private static final String COMPLETE = "Huế 02/06/2027 đến 02/06/2027, 800 nghìn, Ga Huế 08:00–17:00, văn hóa 5";

    @TestConfiguration
    static class FakeAi {
        @Bean
        @Primary
        TripRequirementsExtractor fakeExtractor() {
            return (description, options) -> switch (description) {
                case COMPLETE -> new ExtractedTripRequirements("hue", "2027-06-02", "2027-06-02", "800000",
                        List.of(new ExtractedTripRequirements.ExtractedDay("2027-06-02", "hue-station", "08:00", "17:00")),
                        List.of(new ExtractedInterest("culture", 5)));
                case "timeout" -> throw new AiPrefillException(Reason.TIMEOUT);
                case "malformed" -> throw new AiPrefillException(Reason.INVALID_RESPONSE);
                case "Đi Đà Nẵng hôm nào rảnh" -> new ExtractedTripRequirements("danang", null, null, null, List.of(), List.of());
                default -> new ExtractedTripRequirements("hue", "02/06/2027", null, "800 nghìn",
                        List.of(), List.of(new ExtractedInterest("culture", null)));
            };
        }
    }

    @Test
    void completeRequestProposesAllFieldsWithoutPersisting() throws Exception {
        var owner = signIn("traveler@example.test", "prefill-test-traveler");
        var before = getTrips(owner).body();
        var result = post(PATH, Map.of("description", COMPLETE), owner, true);
        assertThat(result.statusCode()).isEqualTo(200);
        var proposal = json.readTree(result.body());
        assertThat(proposal.get("issues")).isEmpty();
        assertThat(result.body()).contains("hue-station", "800000", "2027-06-02", "culture");
        assertThat(getTrips(owner).body()).isEqualTo(before);
    }

    @Test
    void returnsReviewableProposalWithoutSavingAnyTrip() throws Exception {
        String owner = signIn("traveler@example.test", "prefill-test-traveler");
        String before = getTrips(owner).body();
        var response = post(PATH, Map.of("description", "Đi Huế ngày 02/06/2027 với 800 nghìn, thích văn hóa"), owner, true);
        assertThat(response.statusCode()).isEqualTo(200);
        var proposal = json.readTree(response.body());
        assertThat(proposal.get("cityId").asString()).isEqualTo("hue");
        assertThat(proposal.get("startDate").asString()).isEqualTo("2027-06-02");
        assertThat(proposal.get("budgetVnd").asLong()).isEqualTo(800000);
        assertThat(proposal.get("endDate").isNull()).isTrue();
        assertThat(proposal.get("interests").get(0).get("id").asString()).isEqualTo("culture");
        assertThat(proposal.get("issues").has("interests.culture")).isTrue();
        assertThat(getTrips(owner).body()).isEqualTo(before);
    }

    @Test
    void savesOnlyManuallyConfirmedBudgetAndLeavesAmbiguousFieldsUnknown() throws Exception {
        String owner = signIn("traveler@example.test", "prefill-test-traveler");
        var ambiguous = post(PATH, Map.of("description", "Đi Đà Nẵng hôm nào rảnh"), owner, true);
        assertThat(ambiguous.statusCode()).isEqualTo(200);
        var unknown = json.readTree(ambiguous.body());
        assertThat(unknown.get("cityId").asString()).isEqualTo("danang");
        assertThat(unknown.get("startDate").isNull()).isTrue();
        assertThat(unknown.get("budgetVnd").isNull()).isTrue();
        assertThat(unknown.get("issues").has("startDate")).isTrue();

        var proposal = post(PATH, Map.of("description", "Đi Huế với 800 nghìn"), owner, true);
        assertThat(json.readTree(proposal.body()).get("budgetVnd").asLong()).isEqualTo(800000);
        var saved = postJson("/api/trip-requirements", """
                {"cityId":"hue","startDate":"2027-06-02","endDate":"2027-06-02","budgetVnd":900000,
                 "interests":{"culture":5},"days":[{"date":"2027-06-02","departurePointId":"hue-station","startTime":"08:00","endTime":"12:00"}]}
                """, owner, true);
        assertThat(saved.statusCode()).isEqualTo(201);
        var details = get(saved.headers().firstValue("Location").orElseThrow(), owner);
        assertThat(json.readTree(details.body()).get("budgetVnd").asLong()).isEqualTo(900000);
    }

    @Test
    void timeoutAndMalformedResponseReturnSafeErrorsWithoutSavingAnything() throws Exception {
        var owner = signIn("traveler@example.test", "prefill-test-traveler");
        String before = getTrips(owner).body();
        var timeout = post(PATH, Map.of("description", "timeout"), owner, true);
        assertThat(timeout.statusCode()).isEqualTo(504);
        assertThat(timeout.body()).contains("AI_PREFILL_TIMEOUT");
        var invalid = post(PATH, Map.of("description", "malformed"), owner, true);
        assertThat(invalid.statusCode()).isEqualTo(502);
        assertThat(invalid.body()).contains("AI_PREFILL_INVALID_RESPONSE");
        assertThat(getTrips(owner).body()).isEqualTo(before);
    }

    @Test
    void enforcesTravelerSessionAndValidInputBeforeCallingAi() throws Exception {
        var prompt = Map.of("description", "Đi Huế");
        assertThat(post(PATH, prompt, null, true).statusCode()).isEqualTo(401);
        var admin = signIn("admin@example.test", "prefill-test-admin");
        assertThat(post(PATH, prompt, admin, true).statusCode()).isEqualTo(403);
        var owner = signIn("traveler@example.test", "prefill-test-traveler");
        assertThat(post(PATH, prompt, owner, false).statusCode()).isEqualTo(403);
        assertThat(post(PATH, Map.of("description", " "), owner, true).statusCode()).isEqualTo(400);
        assertThat(post(PATH, Map.of("description", "a".repeat(4001)), owner, true).statusCode()).isEqualTo(400);
    }

    private String signIn(String email, String password) throws Exception {
        var response = post("/api/session", Map.of("email", email, "password", password), null, true);
        assertThat(response.statusCode()).isEqualTo(200);
        return response.headers().firstValue("Set-Cookie").orElseThrow().split(";", 2)[0];
    }

    private HttpResponse<String> post(String path, Map<String, String> body, String cookie, boolean header) throws Exception {
        return postJson(path, json.writeValueAsString(body), cookie, header);
    }

    private HttpResponse<String> postJson(String path, String body, String cookie, boolean header) throws Exception {
        var request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
                .header("Content-Type", "application/json");
        if (header) request.header("X-TravelMate-Request", "1");
        if (cookie != null) request.header("Cookie", cookie);
        try (var client = HttpClient.newHttpClient()) {
            return client.send(request.POST(HttpRequest.BodyPublishers.ofString(body)).build(), HttpResponse.BodyHandlers.ofString());
        }
    }

    private HttpResponse<String> getTrips(String cookie) throws Exception {
        return get("/api/trip-requirements", cookie);
    }

    private HttpResponse<String> get(String path, String cookie) throws Exception {
        try (var client = HttpClient.newHttpClient()) {
            return client.send(HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
                    .header("Cookie", cookie).GET().build(), HttpResponse.BodyHandlers.ofString());
        }
    }
}
