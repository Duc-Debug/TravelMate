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

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class ItineraryCheckApiTest {
    @TempDir
    static Path directory;

    @LocalServerPort
    private int port;

    @DynamicPropertySource
    static void configure(DynamicPropertyRegistry registry) {
        registry.add("travelmate.sqlite.path", () -> directory.resolve("itinerary-test.sqlite3").toString());
    }

    @Test
    void reportsViolationsForAnEvaluationFixture() throws Exception {
        var response = check("""
                {
                  "fixture": {
                    "fixtureVersion": 1,
                    "scenarioId": "TEST",
                    "trip": {"startPointId":"origin","budgetVnd":0,"interests":{"culture":5},
                             "days":[{"date":"2027-06-07","start":"08:00","end":"09:00"}]},
                    "attractions": [{"id":"A","interest":"culture","active":true,"feeVnd":1,"visitMinutes":60,
                                     "openingWindowsByDate":{"2027-06-07":[["08:00","10:00"]]}}],
                    "travelLegs": [{"from":"origin","to":"A","minutes":0}]
                  },
                  "plan": [{"date":"2027-06-07","attractionIds":["A"]}]
                }
                """);
        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.body()).isEqualTo("{\"violations\":[{\"code\":\"BUDGET\",\"amountOverVnd\":1}]}");
        assertThat(response.headers().firstValue("Cache-Control")).contains("no-store");
    }

    @Test
    void rejectsAnIncompleteRequestUsingTheProjectErrorFormat() throws Exception {
        var response = check("{\"fixture\":{},\"plan\":[]}");
        assertThat(response.statusCode()).isEqualTo(400);
        assertThat(response.body()).contains("\"code\":\"INVALID_INPUT\"", "\"fields\":{}");
    }

    @Test
    void rejectsOverlappingOpeningWindowsInEitherOrder() throws Exception {
        var response = check(requestWithWindows("[[\"09:00\",\"10:00\"],[\"08:00\",\"09:30\"]]"));
        assertThat(response.statusCode()).isEqualTo(400);
        assertThat(response.body()).contains("\"code\":\"INVALID_INPUT\"");
    }

    @Test
    void allowsAdjacentOpeningWindowsInEitherOrder() throws Exception {
        var response = check(requestWithWindows("[[\"09:00\",\"10:00\"],[\"08:00\",\"09:00\"]]"));
        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.body()).isEqualTo("{\"violations\":[]}");
    }

    @Test
    void checksFirstLegFromEachDaysOwnStartPoint() throws Exception {
        String body = """
                {
                  "fixture": {
                    "trip": {"startPointId":"hotel","budgetVnd":0,"days":[
                      {"date":"2027-06-07","start":"08:00","end":"12:00"},
                      {"date":"2027-06-08","start":"08:00","end":"12:00","startPointId":"station"}
                    ]},
                    "attractions": [
                      {"id":"A","active":true,"feeVnd":0,"visitMinutes":30,
                       "openingWindowsByDate":{"2027-06-07":[["08:00","12:00"]]}},
                      {"id":"B","active":true,"feeVnd":0,"visitMinutes":30,
                       "openingWindowsByDate":{"2027-06-08":[["08:00","12:00"]]}}
                    ],
                    "travelLegs":[{"from":"hotel","to":"A","minutes":0},
                                  {"from":"hotel","to":"B","minutes":0},
                                  {"from":"station","to":"B","minutes":15}]
                  },
                  "plan":[{"date":"2027-06-07","attractionIds":["A"]},
                          {"date":"2027-06-08","visits":[{"attractionId":"B","start":"08:05"}]}]
                }
                """;
        var response = check(body);
        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.body()).isEqualTo("""
                {"violations":[{"code":"INSUFFICIENT_TRAVEL_TIME","date":"2027-06-08","attractionId":"B","visit":1,"from":"station","to":"B","minutesShort":10}]}
                """.strip());

        var dayOriginsOnly = check(body.replace("\"startPointId\":\"hotel\",\"budgetVnd\"", "\"budgetVnd\"")
                .replace("\"2027-06-07\",\"start\":\"08:00\"", "\"2027-06-07\",\"startPointId\":\"hotel\",\"start\":\"08:00\""));
        assertThat(dayOriginsOnly.statusCode()).isEqualTo(200);
        assertThat(dayOriginsOnly.body()).isEqualTo(response.body());
    }

    private String requestWithWindows(String windows) {
        return """
                {
                  "fixture": {
                    "trip":{"startPointId":"origin","budgetVnd":0,
                            "days":[{"date":"2027-06-07","start":"08:00","end":"10:00"}]},
                    "attractions":[{"id":"A","active":true,"feeVnd":0,"visitMinutes":60,
                                   "openingWindowsByDate":{"2027-06-07":%s}}],
                    "travelLegs":[{"from":"origin","to":"A","minutes":0}]
                  },
                  "plan":[{"date":"2027-06-07","visits":[{"attractionId":"A","start":"08:00"}]}]
                }
                """.formatted(windows);
    }

    private HttpResponse<String> check(String body) throws Exception {
        var request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/api/itineraries/check"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body)).build();
        try (var client = HttpClient.newHttpClient()) {
            return client.send(request, HttpResponse.BodyHandlers.ofString());
        }
    }
}
