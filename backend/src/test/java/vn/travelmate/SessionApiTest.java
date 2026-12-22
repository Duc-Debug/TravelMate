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
    private static final String SAVED_ITINERARY = "/api/trips/1/itinerary";
    private static final String TRANSFER_ITINERARY = "/api/trips/8008/itinerary";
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
    void opensChecksSavesAndReopensADraftWithViolations() throws Exception {
        String owner = cookie(signIn(TRAVELER_EMAIL, TRAVELER_PASSWORD));
        var original = get(SAVED_ITINERARY, owner);
        assertThat(original.statusCode()).isEqualTo(200);
        assertThat(original.body()).contains("\"revision\":0", "\"start\":\"09:00\"", "\"budgetVnd\":100000");
        assertThat(original.body()).contains("\"startPointId\":\"hotel\"",
                "\"travelLegs\":[{\"from\":\"hotel\",\"to\":\"museum\",\"minutes\":15}");
        assertThat(original.headers().firstValue("Cache-Control")).contains("no-store");

        String invalidPlace = itineraryEdit(0, "unknown", "16:45");
        assertThat(writeItinerary(SAVED_ITINERARY, "PUT", owner, invalidPlace, true).statusCode()).isEqualTo(400);
        String updated = itineraryEdit(0, "museum", "16:45");
        var checked = writeItinerary(SAVED_ITINERARY + "/check", "POST", owner, updated, true);
        assertThat(checked.statusCode()).isEqualTo(200);
        assertThat(checked.body()).contains("OPENING_HOURS", "DAY_LIMIT", "\"attractionId\":\"museum\"");
        assertThat(get(SAVED_ITINERARY, owner).body()).isEqualTo(original.body());

        var saved = writeItinerary(SAVED_ITINERARY, "PUT", owner, updated, true);
        assertThat(saved.statusCode()).isEqualTo(200);
        assertThat(saved.body()).contains("\"revision\":1", "OPENING_HOURS", "DAY_LIMIT");
        assertThat(get(SAVED_ITINERARY, owner).body()).contains("\"revision\":1", "\"start\":\"16:45\"");
        assertThat(get("/api/trips", owner).body()).contains("16:45 · Bảo tàng Điêu khắc Chăm", "\"editable\":true");
        var stale = writeItinerary(SAVED_ITINERARY, "PUT", owner, updated, true);
        assertThat(stale.statusCode()).isEqualTo(409);
        assertThat(stale.body()).contains("STALE_ITINERARY");
        assertThat(writeItinerary(SAVED_ITINERARY + "/check", "POST", owner,
                itineraryEdit(1, "museum", "16:45"), true).body()).contains("OPENING_HOURS", "DAY_LIMIT");
    }

    @Test
    void scopesSavedItinerariesToTheOwnerAndRequiresTheWriteHeader() throws Exception {
        assertThat(get(SAVED_ITINERARY, null).statusCode()).isEqualTo(401);
        String outsiderEmail = "draft-outsider@example.test";
        String password = UUID.randomUUID().toString();
        assertThat(register(outsiderEmail, password, null).statusCode()).isEqualTo(201);
        String outsider = cookie(signIn(outsiderEmail, password));
        String admin = cookie(signIn(ADMIN_EMAIL, ADMIN_PASSWORD));
        String body = itineraryEdit(0, "museum", "09:00");

        assertThat(get(SAVED_ITINERARY, admin).statusCode()).isEqualTo(404);
        assertThat(get(SAVED_ITINERARY, outsider).statusCode()).isEqualTo(404);
        assertThat(writeItinerary(SAVED_ITINERARY + "/check", "POST", outsider, body, true).statusCode()).isEqualTo(404);
        assertThat(writeItinerary(SAVED_ITINERARY, "PUT", outsider, body, true).statusCode()).isEqualTo(404);
        String owner = cookie(signIn(TRAVELER_EMAIL, TRAVELER_PASSWORD));
        assertThat(writeItinerary(SAVED_ITINERARY, "PUT", owner, body, false).statusCode()).isEqualTo(403);
    }

    @Test
    void revalidatesAndPersistsAMoveBetweenDaysAsOneDraftRevision() throws Exception {
        String owner = cookie(signIn(TRAVELER_EMAIL, TRAVELER_PASSWORD));
        var original = get(TRANSFER_ITINERARY, owner);
        assertThat(original.statusCode()).isEqualTo(200);
        var mapper = new tools.jackson.databind.ObjectMapper();
        var initialPlan = mapper.readTree(original.body()).get("plan");
        assertThat(mapper.readTree(original.body()).get("attractions").get(0).get("active").asBoolean()).isTrue();
        assertThat(initialPlan.get(0).get("visits").size()).isEqualTo(1);
        assertThat(initialPlan.get(1).get("visits").isEmpty()).isTrue();

        String moved = """
                {"revision":0,"plan":[{"date":"2027-06-05","visits":[]},
                  {"date":"2027-06-06","visits":[{"attractionId":"museum","start":"09:00"}]}]}
                """;
        var check = writeItinerary(TRANSFER_ITINERARY + "/check", "POST", owner, moved, true);
        var expected = mapper.readTree("""
                [{"code":"DAY_LIMIT","date":"2027-06-06"}]
                """);
        assertThat(check.statusCode()).isEqualTo(200);
        assertThat(mapper.readTree(check.body()).get("violations")).isEqualTo(expected);
        assertThat(get(TRANSFER_ITINERARY, owner).body()).isEqualTo(original.body());

        var outsideTrip = moved.replace("2027-06-06", "2027-06-07");
        assertThat(writeItinerary(TRANSFER_ITINERARY, "PUT", owner, outsideTrip, true).statusCode()).isEqualTo(400);
        assertThat(get(TRANSFER_ITINERARY, owner).body()).isEqualTo(original.body());
        var save = writeItinerary(TRANSFER_ITINERARY, "PUT", owner, moved, true);
        assertThat(save.statusCode()).isEqualTo(200);
        assertThat(mapper.readTree(save.body()).get("violations")).isEqualTo(expected);

        var reopened = mapper.readTree(get(TRANSFER_ITINERARY, owner).body());
        assertThat(reopened.get("revision").asLong()).isEqualTo(1);
        assertThat(reopened.get("plan")).isEqualTo(mapper.readTree(moved).get("plan"));
        assertThat(writeItinerary(TRANSFER_ITINERARY, "PUT", owner, moved, true).statusCode()).isEqualTo(409);
    }

    private String itineraryEdit(int revision, String attraction, String start) {
        return """
                {"revision":%d,"plan":[{"date":"2027-06-05","visits":[{"attractionId":"%s","start":"%s"}]}]}
                """.formatted(revision, attraction, start);
    }

    private HttpResponse<String> writeItinerary(String path, String method, String cookie, String body, boolean marked)
            throws Exception {
        var command = request(path).header("Cookie", cookie).header("Content-Type", "application/json");
        if (marked) command.header("X-TravelMate-Request", "1");
        return send(command.method(method, BodyPublishers.ofString(body)).build());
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
    void managesCitiesAndAttractionsAndKeepsTheOwnersHistory() throws Exception {
        var admin = cookie(signIn(ADMIN_EMAIL, ADMIN_PASSWORD));
        var traveler = cookie(signIn(TRAVELER_EMAIL, TRAVELER_PASSWORD));
        var history = get("/api/trips", traveler).body();
        assertThat(history).contains("Bảo tàng Điêu khắc Chăm · 50000 VND");
        String city = """
                {"name":"Thành phố X"}
                """;
        assertThat(write("POST", "/api/cities", null, city).statusCode()).isEqualTo(401);
        assertThat(write("POST", "/api/cities", traveler, city).statusCode()).isEqualTo(403);
        assertThat(get("/api/cities", null).body()).doesNotContain("Thành phố X");
        var created = write("POST", "/api/cities", admin, city);
        assertThat(created.statusCode()).isEqualTo(201);
        var cityId = idOf(created);
        var cityPath = "/api/cities/" + cityId;
        var point = """
                {"cityId":"%s","name":"Bảo tàng","interestId":"culture","visitMinutes":45,"estimatedCostVnd":0}
                """.formatted(cityId);
        var free = write("POST", "/api/attractions", admin, point);
        assertThat(free.statusCode()).isEqualTo(201);
        var pointPath = "/api/attractions/" + idOf(free);
        var paid = point.replace(":0}", ":50000}");
        var edited = write("PUT", pointPath, admin, paid);
        assertThat(edited.statusCode()).isEqualTo(200);
        assertThat(new tools.jackson.databind.ObjectMapper().readTree(edited.body())
                .get("estimatedCostVnd").asInt()).isEqualTo(50000);
        assertThat(get("/api/attractions", null).body()).contains(idOf(free), "50000", "Bảo tàng");
        var second = write("POST", "/api/attractions", admin, point.replace("Bảo tàng", "Điểm B"));
        assertThat(second.statusCode()).isEqualTo(201);
        String inactive = """
                {"active":false}
                """;
        assertThat(write("PATCH", pointPath, traveler, inactive).statusCode()).isEqualTo(403);
        assertThat(write("PATCH", pointPath, admin, inactive).statusCode()).isEqualTo(204);
        assertThat(get("/api/attractions", null).body()).doesNotContain(idOf(free)).contains(idOf(second));
        assertThat(write("PUT", cityPath, admin, city.replace("X", "Y")).statusCode()).isEqualTo(200);
        assertThat(get("/api/cities", null).body()).contains("Thành phố Y");
        assertThat(write("PATCH", cityPath, admin, inactive).statusCode()).isEqualTo(204);
        assertThat(get("/api/cities", null).body()).doesNotContain(cityId);
        assertThat(get("/api/attractions", null).body()).doesNotContain(idOf(second));
        assertThat(write("POST", "/api/attractions", admin, point).statusCode()).isEqualTo(404);

        String changed = """
                {"name":"Tên mới","interestId":"culture","visitMinutes":45,"estimatedCostVnd":0}
                """;
        assertThat(write("PUT", "/api/attractions/museum", admin, changed).statusCode()).isEqualTo(200);
        assertThat(write("PATCH", "/api/attractions/museum", admin, inactive).statusCode()).isEqualTo(204);
        var active = new tools.jackson.databind.ObjectMapper().readTree(get("/api/attractions", null).body());
        assertThat(active.findValues("id").stream().map(tools.jackson.databind.JsonNode::asString).toList())
                .doesNotContain("museum");
        assertThat(write("PUT", "/api/attractions/museum", admin, changed).statusCode()).isEqualTo(404);
        assertThat(get("/api/trips", traveler).body()).isEqualTo(history);
        assertThat(write("PATCH", "/api/cities/danang", admin, inactive).statusCode()).isEqualTo(204);
        assertThat(get("/api/cities", null).body()).doesNotContain("danang");
        assertThat(get("/api/trips", traveler).body()).isEqualTo(history);
        assertThat(get("/api/trips", admin).body()).isEqualTo("[]");
    }

    @Test
    void invalidCatalogFieldsDoNotChangeTheCatalog() throws Exception {
        var admin = cookie(signIn(ADMIN_EMAIL, ADMIN_PASSWORD));
        var before = get("/api/attractions", null).body();
        var valid = """
                {"cityId":"danang","name":"A","interestId":"culture","visitMinutes":45,"estimatedCostVnd":0}
                """;
        assertFieldError(admin, valid.replace("culture", " "), "interestId");
        assertFieldError(admin, valid.replace("culture", "unknown"), "interestId");
        assertFieldError(admin, valid.replace("interestId", "interest"), "interestId");
        assertFieldError(admin, valid.replace("45", "0"), "visitMinutes");
        assertFieldError(admin, valid.replace(":0}", ":-0.5}"), "estimatedCostVnd");
        assertFieldError(admin, valid.replace(":0}", ":-1}"), "estimatedCostVnd");
        assertThat(send(request("/api/attractions").header("Cookie", admin)
                .header("Content-Type", "application/json").POST(BodyPublishers.ofString(valid)).build())
                .statusCode()).isEqualTo(403);
        assertThat(get("/api/attractions", null).body()).isEqualTo(before);
    }

    @Test
    void readsInterestsAndUpdatesById() throws Exception {
        var admin = cookie(signIn(ADMIN_EMAIL, ADMIN_PASSWORD));
        var groups = get("/api/interests", null);
        assertThat(groups.statusCode()).isEqualTo(200);
        assertThat(groups.body()).contains("culture", "Văn hóa", "food", "Ẩm thực", "beach", "Biển", "nature", "Thiên nhiên");
        var city = write("POST", "/api/cities", admin, """
                {"name":"Huế"}
                """);
        var payload = """
                {"cityId":"%s","name":"Chợ","interestId":"culture","visitMinutes":45,"estimatedCostVnd":0}
                """.formatted(idOf(city));
        var point = write("POST", "/api/attractions", admin, payload);
        assertThat(point.body()).contains("culture", "Văn hóa");
        var path = "/api/attractions/" + idOf(point);
        var changed = write("PUT", path, admin, payload.replace("culture", "food"));
        assertThat(changed.statusCode()).isEqualTo(200);
        assertThat(changed.body()).contains("food", "Ẩm thực").doesNotContain("Văn hóa");
        assertThat(write("PUT", path, admin, payload.replace("culture", "unknown")).statusCode()).isEqualTo(400);
        assertThat(get("/api/attractions", null).body()).contains(changed.body());
    }

    private void assertFieldError(String admin, String payload, String field) throws Exception {
        var result = write("POST", "/api/attractions", admin, payload);
        assertThat(result.statusCode()).isEqualTo(400);
        assertThat(new tools.jackson.databind.ObjectMapper().readTree(result.body()).path("fields").has(field)).isTrue();
    }

    private String idOf(HttpResponse<String> response) {
        return new tools.jackson.databind.ObjectMapper().readTree(response.body()).get("id").asString();
    }

    private HttpResponse<String> write(String method, String path, String cookie, String payload) throws Exception {
        var builder = request(path).header("Content-Type", "application/json").header("X-TravelMate-Request", "1");
        if (cookie != null) builder.header("Cookie", cookie);
        return send(builder.method(method, BodyPublishers.ofString(payload)).build());
    }

    @Test
    void onlyAdministratorCanUpdateTheCatalog() throws Exception {
        var traveler = cookie(signIn(TRAVELER_EMAIL, TRAVELER_PASSWORD));
        var admin = cookie(signIn(ADMIN_EMAIL, ADMIN_PASSWORD));
        var city = write("POST", "/api/cities", admin, """
                {"name":"Permission test city"}
                """);
        assertThat(city.statusCode()).isEqualTo(201);
        var museum = write("POST", "/api/attractions", admin, """
                {"cityId":"%s","name":"Original museum","interestId":"culture","visitMinutes":60,"estimatedCostVnd":50000}
                """.formatted(idOf(city)));
        assertThat(museum.statusCode()).isEqualTo(201);
        String path = "/api/attractions/" + idOf(museum);
        String update = """
                {"name":"Updated museum","interestId":"culture","visitMinutes":75,"estimatedCostVnd":0}
                """;
        var original = get("/api/attractions", null).body();

        var rejected = put(path, traveler, update);
        assertThat(rejected.statusCode()).isEqualTo(403);
        assertThat(rejected.body()).contains("FORBIDDEN");
        assertThat(get("/api/attractions", null).body()).isEqualTo(original);

        var saved = put(path, admin, update);
        assertThat(saved.statusCode()).isEqualTo(200);
        assertThat(saved.body()).contains("Updated museum", idOf(city), idOf(museum));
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

    @Test
    void invalidTripDatesAreRejectedAndLeaveTheSavedTripUnchanged() throws Exception {
        String owner = cookie(signIn(TRAVELER_EMAIL, TRAVELER_PASSWORD));
        String path = "/api/trips/1";
        var original = get(path, owner);
        assertThat(original.statusCode()).isEqualTo(200);

        for (String date : new String[] {"+300000-06-05", "2027-6-05", "2027-02-29"}) {
            var invalid = put(path, owner, """
                    {"title":"Invalid update","date":"%s","itinerary":"Changed itinerary"}
                    """.formatted(date));
            assertThat(invalid.statusCode()).isEqualTo(400);
            assertThat(invalid.body()).contains("INVALID_TRIP_DATE", "\"date\"", "Nhập ngày hợp lệ theo định dạng YYYY-MM-DD.");
            assertThat(get(path, owner).body()).isEqualTo(original.body());
        }
    }

    @Test
    void anotherTravelerCannotReadOrUpdateAnOwnersTrip() throws Exception {
        String otherTraveler = "other-traveler@example.test";
        try (var connection = DriverManager.getConnection("jdbc:sqlite:" + directory.resolve("session-test.sqlite3"));
             var statement = connection.prepareStatement("""
                     INSERT INTO accounts (email, role, password_hash)
                     SELECT ?, role, password_hash FROM accounts WHERE email = ?
                     """)) {
            statement.setString(1, otherTraveler);
            statement.setString(2, TRAVELER_EMAIL);
            assertThat(statement.executeUpdate()).isEqualTo(1);
        }
        String owner = cookie(signIn(TRAVELER_EMAIL, TRAVELER_PASSWORD));
        String other = cookie(signIn(otherTraveler, TRAVELER_PASSWORD));
        String path = "/api/trips/1";
        var original = get(path, owner);
        assertThat(original.statusCode()).isEqualTo(200);
        assertThat(get("/api/trips", other).body()).isEqualTo("[]");

        var deniedRead = get(path, other);
        assertThat(deniedRead.statusCode()).isEqualTo(404);
        assertThat(deniedRead.body()).contains("NOT_FOUND").doesNotContain("Đà Nẵng", "Điêu khắc Chăm");
        assertThat(deniedRead.body()).isEqualTo(get("/api/trips/999", other).body());

        var deniedWrite = put(path, other, """
                {"title":"Other traveler update","date":"2027-06-06","itinerary":"Changed itinerary"}
                """);
        assertThat(deniedWrite.statusCode()).isEqualTo(404);
        assertThat(deniedWrite.body()).isEqualTo(deniedRead.body());
        assertThat(get(path, owner).body()).isEqualTo(original.body());
    }

    @Test
    void administratorCannotReadOrUpdateATravelersPrivateTrip() throws Exception {
        String owner = cookie(signIn(TRAVELER_EMAIL, TRAVELER_PASSWORD));
        String administrator = cookie(signIn(ADMIN_EMAIL, ADMIN_PASSWORD));
        String path = "/api/trips/1";
        var original = get(path, owner);
        assertThat(original.statusCode()).isEqualTo(200);

        var deniedRead = get(path, administrator);
        assertThat(deniedRead.statusCode()).isEqualTo(404);
        assertThat(deniedRead.body()).contains("NOT_FOUND").doesNotContain("Đà Nẵng", "Điêu khắc Chăm");

        var deniedWrite = put(path, administrator, """
                {"title":"Administrator update","date":"2027-06-06","itinerary":"Changed itinerary"}
                """);
        assertThat(deniedWrite.statusCode()).isEqualTo(404);
        assertThat(deniedWrite.body()).isEqualTo(deniedRead.body());
        assertThat(get(path, owner).body()).isEqualTo(original.body());
    }

    @Test
    void rejectsCatalogUpdatesWithoutAnActiveSession() throws Exception {
        String path = "/api/attractions/museum";
        String catalog = get("/api/attractions", null).body();
        String update = """
                {"name":"Unauthenticated update","interest":"Culture","visitMinutes":75,"estimatedCostVnd":0}
                """;
        String administrator = cookie(signIn(ADMIN_EMAIL, ADMIN_PASSWORD));

        var anonymous = put(path, null, update);
        assertThat(anonymous.statusCode()).isEqualTo(401);
        assertThat(anonymous.body()).contains("SIGN_IN_REQUIRED");
        assertThat(get("/api/attractions", null).body()).isEqualTo(catalog);

        clock.set(START.plusSeconds(1800));
        var expired = put(path, administrator, update);
        assertThat(expired.statusCode()).isEqualTo(401);
        assertThat(expired.body()).contains("SIGN_IN_REQUIRED");
        assertThat(get("/api/attractions", null).body()).isEqualTo(catalog);
    }

    @Test
    void rejectsAnAdministratorCatalogUpdateWithoutTheRequestHeader() throws Exception {
        String administrator = cookie(signIn(ADMIN_EMAIL, ADMIN_PASSWORD));
        String catalog = get("/api/attractions", null).body();

        var unmarked = send(request("/api/attractions/museum").header("Cookie", administrator)
                .header("Content-Type", "application/json")
                .PUT(BodyPublishers.ofString("""
                        {"name":"Unmarked update","interest":"Culture","visitMinutes":75,"estimatedCostVnd":0}
                        """)).build());
        assertThat(unmarked.statusCode()).isEqualTo(403);
        assertThat(unmarked.body()).contains("REQUEST_REJECTED");
        assertThat(get("/api/attractions", null).body()).isEqualTo(catalog);
    }

    @Test
    void privateTripEndpointsRequireAnActiveSession() throws Exception {
        String path = "/api/trips/1";
        String update = """
                {"title":"Unauthenticated update","date":"2027-06-06","itinerary":"Changed itinerary"}
                """;
        String owner = cookie(signIn(TRAVELER_EMAIL, TRAVELER_PASSWORD));
        var original = get(path, owner);
        assertThat(original.statusCode()).isEqualTo(200);

        var anonymousRead = get(path, null);
        var anonymousWrite = put(path, null, update);
        assertThat(anonymousRead.statusCode()).isEqualTo(401);
        assertThat(anonymousRead.body()).contains("SIGN_IN_REQUIRED").doesNotContain("Đà Nẵng", "Điêu khắc Chăm");
        assertThat(anonymousRead.headers().firstValue("Cache-Control")).contains("no-store");
        assertThat(anonymousWrite.statusCode()).isEqualTo(401);
        assertThat(anonymousWrite.body()).isEqualTo(anonymousRead.body());

        clock.set(START.plusSeconds(1800));
        assertThat(get(path, owner).statusCode()).isEqualTo(401);
        assertThat(put(path, owner, update).statusCode()).isEqualTo(401);
        String newSession = cookie(signIn(TRAVELER_EMAIL, TRAVELER_PASSWORD));
        assertThat(get(path, newSession).body()).isEqualTo(original.body());
    }

    @Test
    void writesRequireTheRequestHeaderAndValidFields() throws Exception {
        String owner = cookie(signIn(TRAVELER_EMAIL, TRAVELER_PASSWORD));
        String admin = cookie(signIn(ADMIN_EMAIL, ADMIN_PASSWORD));
        String path = "/api/trips/1";
        var original = get(path, owner).body();
        var unmarked = send(request(path).header("Cookie", owner).header("Content-Type", "application/json")
                .PUT(BodyPublishers.ofString("""
                        {"title":"Unmarked update","date":"2027-06-06","itinerary":"Changed itinerary"}
                        """)).build());
        assertThat(unmarked.statusCode()).isEqualTo(403);
        assertThat(unmarked.body()).contains("REQUEST_REJECTED");

        var invalidTrip = put(path, owner, """
                {"title":"Invalid update","date":"2027-06-06","itinerary":" "}
                """);
        assertThat(invalidTrip.statusCode()).isEqualTo(400);
        assertThat(invalidTrip.body()).contains("INVALID_TRIP_ITINERARY");
        assertThat(get(path, owner).body()).isEqualTo(original);

        var originalCatalog = get("/api/attractions", null).body();
        var invalidAttraction = put("/api/attractions/market", admin, """
                {"name":"Invalid attraction","interestId":"culture","visitMinutes":45}
                """);
        assertThat(invalidAttraction.statusCode()).isEqualTo(400);
        assertThat(invalidAttraction.body()).contains("estimatedCostVnd");
        assertThat(get("/api/attractions", null).body()).isEqualTo(originalCatalog);
    }

    private HttpResponse<String> put(String path, String cookie, String json) throws Exception {
        var request = request(path).header("Content-Type", "application/json").header("X-TravelMate-Request", "1");
        if (cookie != null) {
            request.header("Cookie", cookie);
        }
        return send(request.PUT(BodyPublishers.ofString(json)).build());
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

    @Test
    void travelerCanCreateAndReopenRequirementsWithZeroBudget() throws Exception {
        String owner = cookie(signIn(TRAVELER_EMAIL, TRAVELER_PASSWORD));
        var created = postRequirements(owner, validRequirements());
        assertThat(created.statusCode()).isEqualTo(201);
        String resource = created.headers().firstValue("Location").orElseThrow();

        String newSession = cookie(signIn(TRAVELER_EMAIL, TRAVELER_PASSWORD));
        var saved = get(resource, newSession);
        assertThat(saved.statusCode()).isEqualTo(200);
        assertThat(saved.body()).contains("Huế", "2027-06-01", "2027-06-02", "hue-station", "hue-south-terminal",
                "08:00", "12:00", "09:00", "15:00", "\"culture\":5", "\"nature\":1", "\"budgetVnd\":0");
        assertThat(get("/api/trip-requirements", newSession).body()).contains("Huế", "2027-06-02");

        String otherEmail = "other-requirements@example.test";
        assertThat(register(otherEmail, TRAVELER_PASSWORD, null).statusCode()).isEqualTo(201);
        String other = cookie(signIn(otherEmail, TRAVELER_PASSWORD));
        assertThat(get(resource, other).statusCode()).isEqualTo(404);
        assertThat(get("/api/trip-requirements", other).body()).isEqualTo("[]");
        assertThat(get(resource, null).statusCode()).isEqualTo(401);
    }

    @Test
    void invalidRequirementsReturnFieldErrorsAndAreNotSaved() throws Exception {
        String owner = cookie(signIn(TRAVELER_EMAIL, TRAVELER_PASSWORD));
        var original = get("/api/trip-requirements", owner).body();
        var invalid = postRequirements(owner, validRequirements()
                .replace("\"endDate\":\"2027-06-02\"", "\"endDate\":\"2027-05-31\"")
                .replace("\"hue-south-terminal\"", "\"\"")
                .replace("\"15:00\"", "\"08:00\"")
                .replace("\"culture\":5", "\"culture\":6")
                .replace("\"nature\":1", "\"nature\":1.5")
                .replace("\"budgetVnd\":0", "\"budgetVnd\":-1"));
        assertThat(invalid.statusCode()).isEqualTo(400);
        assertThat(invalid.body()).contains("INVALID_TRIP_REQUIREMENTS", "endDate", "days[1].departurePointId",
                "days[1].endTime", "interests.culture", "interests.nature", "budgetVnd");
        assertThat(get("/api/trip-requirements", owner).body()).isEqualTo(original);
    }

    @Test
    void requirementsUseOnlyDeparturePointsFromAnActiveCity() throws Exception {
        try (var connection = DriverManager.getConnection("jdbc:sqlite:" + directory.resolve("session-test.sqlite3"));
             var statement = connection.createStatement()) {
            statement.executeUpdate("INSERT INTO cities (id, name, active) VALUES ('inactive-test', 'Inactive test city', 0)");
            statement.executeUpdate("INSERT INTO cities (id, name, active) VALUES ('other-test-city', 'Other test city', 1)");
            statement.executeUpdate("INSERT INTO trip_departure_points (id, city_id, name) VALUES ('other-test-station', 'other-test-city', 'Other station')");
        }
        String owner = cookie(signIn(TRAVELER_EMAIL, TRAVELER_PASSWORD));
        var options = get("/api/trip-requirements/options", owner);
        assertThat(options.statusCode()).isEqualTo(200);
        assertThat(options.body()).contains("hue-station", "other-test-station").doesNotContain("inactive-test");

        var wrongCityPoint = postRequirements(owner, validRequirements().replace("hue-station", "other-test-station"));
        assertThat(wrongCityPoint.statusCode()).isEqualTo(400);
        assertThat(wrongCityPoint.body()).contains("days[0].departurePointId");

        var inactive = postRequirements(owner, validRequirements().replace("\"cityId\":\"hue\"", "\"cityId\":\"inactive-test\""));
        assertThat(inactive.statusCode()).isEqualTo(400);
        assertThat(inactive.body()).contains("\"cityId\"");
    }

    private HttpResponse<String> postRequirements(String owner, String body) throws Exception {
        return send(request("/api/trip-requirements").header("Cookie", owner)
                .header("Content-Type", "application/json").header("X-TravelMate-Request", "1")
                .POST(BodyPublishers.ofString(body)).build());
    }

    @Test
    void revisesRequirementsAndDraftTogetherAndRequiresConsentToRemoveVisits() throws Exception {
        String admin = cookie(signIn(ADMIN_EMAIL, ADMIN_PASSWORD));
        String owner = cookie(signIn(TRAVELER_EMAIL, TRAVELER_PASSWORD));
        assertThat(put("/api/attractions/museum/opening-hours", admin, """
                {"days":[{"dayOfWeek":"SUNDAY","windows":[{"openTime":"08:00","closeTime":"17:00"}]}]}
                """).statusCode()).isEqualTo(200);
        assertThat(put("/api/cities/danang/travel-legs", admin, """
                {"legs":[{"fromKind":"START_POINT","fromId":"da-nang-station","toAttractionId":"museum","minutes":15},
                         {"fromKind":"START_POINT","fromId":"da-nang-airport","toAttractionId":"museum","minutes":15}]}
                """).statusCode()).isEqualTo(200);
        String first = """
                {"date":"2027-06-05","departurePointId":"da-nang-station","startTime":"08:30","endTime":"17:00"}
                """.strip();
        String second = first.replace("2027-06-05", "2027-06-06");
        String requirements = """
                {"cityId":"danang","startDate":"2027-06-05","endDate":"2027-06-06","budgetVnd":100000,
                 "interests":{"culture":5},"days":[%s,%s]}
                """.formatted(first, second);
        var created = postRequirements(owner, requirements);
        assertThat(created.statusCode()).isEqualTo(201);
        String resource = created.headers().firstValue("Location").orElseThrow();
        var mapper = new tools.jackson.databind.ObjectMapper();
        long tripId = mapper.readTree(get(resource, owner).body()).path("itineraryId").asLong();
        assertThat(tripId).isPositive();
        String draft = "/api/trips/" + tripId + "/itinerary";
        var withVisit = put(draft, owner, """
                {"revision":0,"plan":[{"date":"2027-06-06","visits":[{"attractionId":"museum","start":"09:00"}]}]}
                """);
        assertThat(withVisit.statusCode()).isEqualTo(200);
        assertThat(mapper.readTree(withVisit.body()).path("violations").isEmpty()).isTrue();
        assertThat(write("POST", draft + "/confirm", owner, "{\"revision\":1}").statusCode()).isEqualTo(200);

        var tighter = requirements.replace("100000", "0").replace("\"culture\":5", "\"culture\":2")
                .replace(second, second.replace("17:00", "09:20").replace("da-nang-station", "da-nang-airport"));
        String edit = """
                {"revision":2,"requirements":%s}
                """.formatted(tighter);
        var revised = put(resource, owner, edit);
        assertThat(revised.statusCode()).as(revised.body()).isEqualTo(200);
        assertThat(revised.body()).contains("DAY_LIMIT", "BUDGET", "\"itineraryRevision\":3");
        assertThat(get(resource, owner).body()).contains("da-nang-airport", "\"culture\":2", "\"budgetVnd\":0");
        var beforeCancel = get(draft, owner).body();
        assertThat(beforeCancel).contains("\"status\":\"DRAFT\"", "09:20", "\"attractionId\":\"museum\"");
        assertThat(put(resource, owner, edit).statusCode()).isEqualTo(409);
        assertThat(put(resource, admin, edit).statusCode()).isEqualTo(403);

        String shortened = tighter.replace("\"endDate\":\"2027-06-06\"", "\"endDate\":\"2027-06-05\"")
                .replace("," + second.replace("17:00", "09:20").replace("da-nang-station", "da-nang-airport"), "");
        String remove = """
                {"revision":3,"allowVisitRemoval":%s,"requirements":%s}
                """;
        var warning = put(resource, owner, remove.formatted(false, shortened));
        assertThat(warning.statusCode()).isEqualTo(409);
        assertThat(warning.body()).contains("VISITS_WOULD_BE_REMOVED");
        assertThat(get(draft, owner).body()).isEqualTo(beforeCancel);
        assertThat(get(resource, owner).body()).contains("\"endDate\":\"2027-06-06\"");

        assertThat(put(resource, owner, remove.formatted(true, shortened)).statusCode()).isEqualTo(200);
        String newSession = cookie(signIn(TRAVELER_EMAIL, TRAVELER_PASSWORD));
        assertThat(get(draft, newSession).body()).contains("\"plan\":[]").doesNotContain("2027-06-06");
        assertThat(get(resource, newSession).body()).contains("\"endDate\":\"2027-06-05\"");
    }

    @Test
    void previewsUpdatedPreferencesAndReplacesOnlyAfterExplicitSave() throws Exception {
        String owner = cookie(signIn(TRAVELER_EMAIL, TRAVELER_PASSWORD));
        String admin = cookie(signIn(ADMIN_EMAIL, ADMIN_PASSWORD));
        String cityId = idOf(write("POST", "/api/cities", admin, "{\"name\":\"Preview test city\"}"));
        String cityPath = "/api/cities/" + cityId;
        String station = idOf(write("POST", cityPath + "/start-points", admin, "{\"name\":\"Preview station\"}"));
        String airport = idOf(write("POST", cityPath + "/start-points", admin, "{\"name\":\"Preview airport\"}"));
        String attraction = """
                {"cityId":"%s","name":"%s","interestId":"%s","visitMinutes":60,"estimatedCostVnd":%d}
                """;
        String museum = idOf(write("POST", "/api/attractions", admin,
                attraction.formatted(cityId, "Preview museum", "culture", 50000)));
        String beach = idOf(write("POST", "/api/attractions", admin,
                attraction.formatted(cityId, "Preview beach", "nature", 0)));
        String hours = """
                {"days":[{"dayOfWeek":"SUNDAY","windows":[{"openTime":"08:00","closeTime":"17:00"}]}]}
                """;
        assertThat(put("/api/attractions/" + museum + "/opening-hours", admin, hours).statusCode()).isEqualTo(200);
        assertThat(put("/api/attractions/" + beach + "/opening-hours", admin, hours).statusCode()).isEqualTo(200);
        assertThat(put(cityPath + "/travel-legs", admin, """
                {"legs":[{"fromKind":"START_POINT","fromId":"%s","toAttractionId":"%s","minutes":15},
                         {"fromKind":"START_POINT","fromId":"%s","toAttractionId":"%s","minutes":20},
                         {"fromKind":"START_POINT","fromId":"%s","toAttractionId":"%s","minutes":15}]}
                """.formatted(station, museum, airport, beach, airport, museum)).statusCode()).isEqualTo(200);
        String requirements = """
                {"cityId":"%s","startDate":"2027-06-06","endDate":"2027-06-06","budgetVnd":100000,
                 "interests":{"culture":5},"days":[{"date":"2027-06-06","departurePointId":"%s",
                 "startTime":"08:30","endTime":"10:00"}]}
                """.formatted(cityId, station);
        var created = postRequirements(owner, requirements);
        assertThat(created.statusCode()).isEqualTo(201);
        String resource = created.headers().firstValue("Location").orElseThrow();
        var mapper = new tools.jackson.databind.ObjectMapper();
        long tripId = mapper.readTree(get(resource, owner).body()).path("itineraryId").asLong();
        String draft = "/api/trips/" + tripId + "/itinerary";
        var plan = """
                {"revision":%d,"plan":[{"date":"2027-06-06","visits":[{"attractionId":"%s","start":"%s"}]}]}
                """;
        assertThat(put(draft, owner, plan.formatted(0, museum, "08:45")).statusCode()).isEqualTo(200);
        var updated = requirements.replace("culture", "nature").replace(station, airport)
                .replace("08:30", "09:00").replace("10:00", "10:30");
        assertThat(put(resource, owner, "{\"revision\":1,\"requirements\":" + updated + "}").statusCode()).isEqualTo(200);
        String previous = get(draft, owner).body();
        assertThat(previous).contains("\"revision\":2", "\"attractionId\":\"" + museum + "\"");

        String previewBody = "{\"revision\":2}";
        assertThat(write("POST", draft + "/preview", null, previewBody).statusCode()).isEqualTo(401);
        assertThat(write("POST", draft + "/preview", admin, previewBody).statusCode()).isEqualTo(404);
        assertThat(write("POST", draft + "/preview", owner, "{\"revision\":1}").statusCode()).isEqualTo(409);
        var preview = write("POST", draft + "/preview", owner, previewBody);
        assertThat(preview.statusCode()).as(preview.body()).isEqualTo(200);
        var generated = mapper.readTree(preview.body());
        assertThat(generated.path("canConfirm").asBoolean()).isTrue();
        assertThat(generated.path("totalCostVnd").asLong()).isZero();
        assertThat(generated.path("totalTravelMinutes").asInt()).isEqualTo(20);
        assertThat(generated.path("days").path(0).path("visits").size()).isEqualTo(1);
        assertThat(generated.path("days").path(0).path("visits").path(0).path("attractionId").asText()).isEqualTo(beach);
        assertThat(generated.path("days").path(0).path("visits").path(0).path("start").asText()).startsWith("09:20");
        assertThat(get(draft, owner).body()).isEqualTo(previous);

        String replacement = plan.formatted(2, beach, "09:20");
        var emptyReplace = put(draft + "/replace", owner, "{\"revision\":2,\"plan\":[]}");
        assertThat(emptyReplace.statusCode()).isEqualTo(400);
        assertThat(emptyReplace.body()).contains("EMPTY_ITINERARY");
        var invalidReplace = put(draft + "/replace", owner, replacement.replace("09:20", "08:45"));
        assertThat(invalidReplace.statusCode()).isEqualTo(400);
        assertThat(invalidReplace.body()).contains("ITINERARY_HAS_VIOLATIONS");
        assertThat(writeItinerary(draft + "/replace", "PUT", owner, replacement, false).statusCode()).isEqualTo(403);
        assertThat(put(draft + "/replace", admin, replacement).statusCode()).isEqualTo(404);
        assertThat(get(draft, owner).body()).isEqualTo(previous);

        var result = put(draft + "/replace", owner, replacement);
        assertThat(result.statusCode()).isEqualTo(200);
        assertThat(result.body()).contains("\"revision\":3", "\"status\":\"DRAFT\"", "\"violations\":[]");
        assertThat(put(draft + "/replace", owner, replacement).statusCode()).isEqualTo(409);
        String freshSession = cookie(signIn(TRAVELER_EMAIL, TRAVELER_PASSWORD));
        assertThat(get(draft, freshSession).body())
                .contains("\"revision\":3", "\"attractionId\":\"" + beach + "\"", "09:20")
                .doesNotContain("\"attractionId\":\"" + museum + "\"");
        assertThat(get("/api/trips", freshSession).body()).contains("09:20 · Preview beach · 0 VND");

        var tighter = updated.replace("10:30", "09:30").replace("100000", "0");
        assertThat(put(resource, owner, "{\"revision\":3,\"requirements\":" + tighter + "}").statusCode()).isEqualTo(200);
        String beforeEmpty = get(draft, owner).body();
        var empty = write("POST", draft + "/preview", owner, "{\"revision\":4}");
        assertThat(empty.statusCode()).isEqualTo(200);
        assertThat(empty.body()).contains("\"empty\":true", "\"canConfirm\":false");
        assertThat(get(draft, owner).body()).isEqualTo(beforeEmpty);
    }

    private static String validRequirements() {
        return """
                {"cityId":"hue","startDate":"2027-06-01","endDate":"2027-06-02","budgetVnd":0,
                 "interests":{"culture":5,"nature":1},"days":[
                   {"date":"2027-06-01","departurePointId":"hue-station","startTime":"08:00","endTime":"12:00"},
                   {"date":"2027-06-02","departurePointId":"hue-south-terminal","startTime":"09:00","endTime":"15:00"}
                 ]}
                """;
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
