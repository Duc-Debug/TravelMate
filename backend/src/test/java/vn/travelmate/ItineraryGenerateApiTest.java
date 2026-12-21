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
class ItineraryGenerateApiTest {
    @TempDir
    static Path directory;

    @LocalServerPort
    private int port;

    @DynamicPropertySource
    static void configure(DynamicPropertyRegistry registry) {
        registry.add("travelmate.sqlite.path", () -> directory.resolve("itinerary-generate-test.sqlite3").toString());
    }

    @Test
    void generatesFeasibleItineraryForSc01WithWaitingAndLegTimes() throws Exception {
        var response = generate("""
                {
                  "fixture": {
                    "trip": {"startPointId":"O","budgetVnd":100000,"days":[
                      {"date":"2027-06-07","start":"08:00","end":"17:00"}
                    ]},
                    "attractions": [
                      {"id":"A","active":true,"feeVnd":50000,"visitMinutes":120,
                       "openingWindowsByDate":{"2027-06-07":[["09:00","17:00"]]}},
                      {"id":"B","active":true,"feeVnd":40000,"visitMinutes":60,
                       "openingWindowsByDate":{"2027-06-07":[["08:00","10:00"]]}}
                    ],
                    "travelLegs": [
                      {"from":"O","to":"A","minutes":15},
                      {"from":"O","to":"B","minutes":15},
                      {"from":"A","to":"B","minutes":15},
                      {"from":"B","to":"A","minutes":15}
                    ]
                  },
                  "rankedAttractionIds": ["A", "B"]
                }
                """);

        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.headers().firstValue("Cache-Control")).contains("no-store");
        assertThat(response.body()).contains(
                "\"feasible\":true",
                "\"empty\":false",
                "\"canConfirm\":true",
                "\"attractionId\":\"B\"",
                "\"attractionId\":\"A\"",
                "\"violations\":[]"
        );
    }

    @Test
    void returnsEmptyDayAndBlocksConfirmationWhenAllAttractionsClosed() throws Exception {
        var response = generate("""
                {
                  "fixture": {
                    "trip": {"startPointId":"O","budgetVnd":100000,"days":[
                      {"date":"2027-06-07","start":"08:00","end":"17:00"}
                    ]},
                    "attractions": [
                      {"id":"A","active":true,"feeVnd":50000,"visitMinutes":60,"openingWindowsByDate":{}}
                    ],
                    "travelLegs": [{"from":"O","to":"A","minutes":15}]
                  },
                  "rankedAttractionIds": ["A"]
                }
                """);

        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.body()).contains("\"feasible\":false", "\"empty\":true", "\"canConfirm\":false", "đóng cửa");
    }

    @Test
    void rejectsUnknownRankedAttractionId() throws Exception {
        var response = generate("""
                {
                  "fixture": {
                    "trip": {"startPointId":"O","budgetVnd":100000,"days":[
                      {"date":"2027-06-07","start":"08:00","end":"17:00"}
                    ]},
                    "attractions": [
                      {"id":"A","active":true,"feeVnd":50000,"visitMinutes":60,"openingWindowsByDate":{}}
                    ],
                    "travelLegs": []
                  },
                  "rankedAttractionIds": ["UNKNOWN"]
                }
                """);

        assertThat(response.statusCode()).isEqualTo(400);
        assertThat(response.body()).contains("\"code\":\"INVALID_INPUT\"");
    }

    private HttpResponse<String> generate(String body) throws Exception {
        var request = HttpRequest.newBuilder(URI.create("http://localhost:%d/api/itineraries/generate".formatted(port)))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();
        return HttpClient.newHttpClient().send(request, HttpResponse.BodyHandlers.ofString());
    }
}
