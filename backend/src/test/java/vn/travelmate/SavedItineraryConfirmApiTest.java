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
class SavedItineraryConfirmApiTest {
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
        registry.add("travelmate.sqlite.path", () -> directory.resolve("confirm-test.sqlite3").toString());
        registry.add("travelmate.demo.enabled", () -> "true");
        registry.add("travelmate.demo.traveler-password", () -> TRAVELER_PASSWORD);
        registry.add("travelmate.demo.administrator-password", () -> ADMIN_PASSWORD);
    }

    @Test
    void confirmsValidItineraryReopensItAndReturnsToDraftWhenEdited() throws Exception {
        String travelerCookie = signIn(TRAVELER_EMAIL, TRAVELER_PASSWORD);
        String adminCookie = signIn(ADMIN_EMAIL, ADMIN_PASSWORD);

        var unauthConfirm = post("/api/trips/1/itinerary/confirm", "{\"revision\":0}", null);
        assertThat(unauthConfirm.statusCode()).isEqualTo(401);

        var wrongOwnerConfirm = post("/api/trips/1/itinerary/confirm", "{\"revision\":0}", adminCookie);
        assertThat(wrongOwnerConfirm.statusCode()).isEqualTo(404);

        var initial = JSON.readTree(get("/api/trips/1/itinerary", travelerCookie).body());
        assertThat(initial.get("status").asText()).isEqualTo("DRAFT");
        long rev0 = initial.get("revision").asLong();

        var confirmed = post("/api/trips/1/itinerary/confirm", "{\"revision\":" + rev0 + "}", travelerCookie);
        assertThat(confirmed.statusCode()).isEqualTo(200);
        var confirmedJson = JSON.readTree(confirmed.body());
        assertThat(confirmedJson.get("status").asText()).isEqualTo("CONFIRMED");
        long rev1 = confirmedJson.get("revision").asLong();
        assertThat(rev1).isEqualTo(rev0 + 1);

        var staleConfirm = post("/api/trips/1/itinerary/confirm", "{\"revision\":" + rev0 + "}", travelerCookie);
        assertThat(staleConfirm.statusCode()).isEqualTo(409);

        var reopened = JSON.readTree(get("/api/trips/1/itinerary", travelerCookie).body());
        assertThat(reopened.get("status").asText()).isEqualTo("CONFIRMED");
        assertThat(reopened.get("plan").get(0).get("visits")).hasSize(1);

        var edited = put("/api/trips/1/itinerary", """
                {"revision":%d,"plan":[{"date":"2027-06-05","visits":[{"attractionId":"museum","start":"16:45"}]}]}
                """.formatted(rev1), travelerCookie);
        assertThat(edited.statusCode()).isEqualTo(200);
        var editedJson = JSON.readTree(edited.body());
        assertThat(editedJson.get("status").asText()).isEqualTo("DRAFT");
        assertThat(editedJson.get("violations")).isNotEmpty();
        long rev2 = editedJson.get("revision").asLong();

        var invalidConfirm = post("/api/trips/1/itinerary/confirm", "{\"revision\":" + rev2 + "}", travelerCookie);
        assertThat(invalidConfirm.statusCode()).isEqualTo(400);

        var emptied = put("/api/trips/1/itinerary", """
                {"revision":%d,"plan":[{"date":"2027-06-05","visits":[]}]}
                """.formatted(rev2), travelerCookie);
        assertThat(emptied.statusCode()).isEqualTo(200);
        long rev3 = JSON.readTree(emptied.body()).get("revision").asLong();

        var emptyConfirm = post("/api/trips/1/itinerary/confirm", "{\"revision\":" + rev3 + "}", travelerCookie);
        assertThat(emptyConfirm.statusCode()).isEqualTo(400);

        var afterRejected = JSON.readTree(get("/api/trips/1/itinerary", travelerCookie).body());
        assertThat(afterRejected.get("status").asText()).isEqualTo("DRAFT");
    }

    @Test
    void tripListReflectsItineraryStatusAndIsolatesAccounts() throws Exception {
        String travelerCookie = signIn(TRAVELER_EMAIL, TRAVELER_PASSWORD);
        var beforeConfirm = JSON.readTree(get("/api/trips", travelerCookie).body());
        assertThat(beforeConfirm).hasSize(2);
        assertThat(beforeConfirm.get(0).get("id").asLong()).isEqualTo(1L);
        assertThat(beforeConfirm.get(0).get("status").asText()).isEqualTo("DRAFT");
        assertThat(beforeConfirm.get(0).get("editable").asBoolean()).isTrue();
        assertThat(beforeConfirm.get(1).get("status").asText()).isEqualTo("DRAFT");

        long rev = JSON.readTree(get("/api/trips/1/itinerary", travelerCookie).body()).get("revision").asLong();
        var prepared = put("/api/trips/1/itinerary", """
                {"revision":%d,"plan":[{"date":"2027-06-05","visits":[{"attractionId":"museum","start":"09:00"}]}]}
                """.formatted(rev), travelerCookie);
        assertThat(prepared.statusCode()).isEqualTo(200);
        long draftRev = JSON.readTree(prepared.body()).get("revision").asLong();

        var confirmed = post("/api/trips/1/itinerary/confirm", "{\"revision\":" + draftRev + "}", travelerCookie);
        assertThat(confirmed.statusCode()).isEqualTo(200);

        var afterConfirm = JSON.readTree(get("/api/trips", travelerCookie).body());
        assertThat(afterConfirm.get(0).get("status").asText()).isEqualTo("CONFIRMED");

        String secondEmail = "second-traveler@example.test";
        String secondPassword = UUID.randomUUID().toString();
        var registered = post("/api/accounts",
                "{\"email\":\"" + secondEmail + "\",\"password\":\"" + secondPassword + "\"}", null);
        assertThat(registered.statusCode()).isEqualTo(201);
        String secondCookie = signIn(secondEmail, secondPassword);
        var secondTrips = JSON.readTree(get("/api/trips", secondCookie).body());
        assertThat(secondTrips).isEmpty();

        String reSignedTraveler = signIn(TRAVELER_EMAIL, TRAVELER_PASSWORD);
        var reopenedList = JSON.readTree(get("/api/trips", reSignedTraveler).body());
        assertThat(reopenedList).hasSize(2);
        assertThat(reopenedList.get(0).get("status").asText()).isEqualTo("CONFIRMED");
        assertThat(reopenedList.get(1).get("status").asText()).isEqualTo("DRAFT");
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
