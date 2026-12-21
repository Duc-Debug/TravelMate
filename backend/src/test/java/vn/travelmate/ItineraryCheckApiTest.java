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

    private HttpResponse<String> check(String body) throws Exception {
        var request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/api/itineraries/check"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body)).build();
        try (var client = HttpClient.newHttpClient()) {
            return client.send(request, HttpResponse.BodyHandlers.ofString());
        }
    }
}
