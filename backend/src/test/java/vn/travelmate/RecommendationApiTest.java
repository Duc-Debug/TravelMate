package vn.travelmate;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpResponse;
import java.nio.file.Path;
import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class RecommendationApiTest {
    @TempDir
    static Path directory;

    @LocalServerPort
    private int port;

    private final HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();

    @DynamicPropertySource
    static void configuration(DynamicPropertyRegistry registry) {
        registry.add("travelmate.sqlite.path", () -> directory.resolve("recommendation-test.sqlite3").toString());
        registry.add("travelmate.demo.enabled", () -> "false");
    }

    @Test
    void ranksBeachAheadOfSamePriceCultureAndReturnsDetails() throws Exception {
        var response = post("""
                {
                  "city": "Đà Nẵng",
                  "budgetVnd": 100000,
                  "preferences": [
                    { "interest": "Biển", "weight": 5 },
                    { "interest": "Văn hóa", "weight": 2 }
                  ]
                }
                """);

        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.body())
                .contains("\"id\":\"dn-son-tra-peninsula\"")
                .contains("\"matchedInterests\"")
                .contains("\"openingHours\"")
                .contains("\"description\"")
                .doesNotContain("dn-closed-gallery");
        assertThat(response.body().indexOf("dn-my-khe"))
                .isLessThan(response.body().indexOf("dn-cham-museum"));
    }

    @Test
    void returnsEmptyStateWithReasonWhenNoAttractionMatchesCity() throws Exception {
        var response = post("""
                {
                  "city": "Huế",
                  "budgetVnd": 100000,
                  "preferences": [
                    { "interest": "Biển", "weight": 4 }
                  ]
                }
                """);

        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.body())
                .contains("\"items\":[]")
                .contains("Không có điểm tham quan đang hoạt động tại thành phố đã chọn.");
    }

    @Test
    void rejectsInvalidBudgetAndPreferenceWeightsWithFieldErrors() throws Exception {
        var response = post("""
                {
                  "city": "Đà Nẵng",
                  "budgetVnd": -1,
                  "preferences": [
                    { "interest": "Biển", "weight": 6 }
                  ]
                }
                """);

        assertThat(response.statusCode()).isEqualTo(400);
        assertThat(response.body())
                .contains("\"code\":\"INVALID_INPUT\"")
                .contains("\"budgetVnd\"")
                .contains("\"preferences[0].weight\"");
    }

    private HttpResponse<String> post(String json) throws Exception {
        var request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/api/recommendations"))
                .header("Content-Type", "application/json")
                .POST(BodyPublishers.ofString(json))
                .build();
        return client.send(request, HttpResponse.BodyHandlers.ofString());
    }
}
