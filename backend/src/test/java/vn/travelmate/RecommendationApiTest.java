package vn.travelmate;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.CookieManager;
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

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class RecommendationApiTest {
    private static final String ADMIN_EMAIL = "admin@example.test";
    private static final String TRAVELER_PASSWORD = UUID.randomUUID().toString();
    private static final String ADMIN_PASSWORD = UUID.randomUUID().toString();

    @TempDir
    static Path directory;

    @LocalServerPort
    private int port;

    private final CookieManager cookies = new CookieManager();
    private final HttpClient client = HttpClient.newBuilder()
            .cookieHandler(cookies)
            .connectTimeout(Duration.ofSeconds(5))
            .build();

    @DynamicPropertySource
    static void configuration(DynamicPropertyRegistry registry) {
        registry.add("travelmate.sqlite.path", () -> directory.resolve("recommendation-test.sqlite3").toString());
        registry.add("travelmate.demo.enabled", () -> "true");
        registry.add("travelmate.demo.traveler-password", () -> TRAVELER_PASSWORD);
        registry.add("travelmate.demo.administrator-password", () -> ADMIN_PASSWORD);
    }

    @Test
    void ranksCatalogAttractionsByWeightAndReturnsDetails() throws Exception {
        var response = post("/api/recommendations", """
                {
                  "city": "Đà Nẵng",
                  "budgetVnd": 100000,
                  "preferences": [
                    { "interest": "Thiên nhiên", "weight": 5 },
                    { "interest": "Văn hóa", "weight": 2 }
                  ]
                }
                """);

        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.body())
                .contains("\"id\":\"beach\"")
                .contains("\"matchedInterests\"")
                .contains("\"openingHours\"")
                .contains("\"description\"");
        assertThat(response.body().indexOf("\"id\":\"beach\""))
                .isLessThan(response.body().indexOf("\"id\":\"museum\""));
    }

    @Test
    void reflectsAdministratorCatalogUpdatesInRecommendations() throws Exception {
        var signIn = postWithHeader("/api/session", """
                {"email":"%s","password":"%s"}
                """.formatted(ADMIN_EMAIL, ADMIN_PASSWORD));
        assertThat(signIn.statusCode()).isEqualTo(200);

        var updated = putWithHeader("/api/attractions/museum", """
                {
                  "cityId": "danang",
                  "name": "Bảo tàng Điêu khắc Chăm",
                  "interestId": "beach",
                  "visitMinutes": 75,
                  "estimatedCostVnd": 15000
                }
                """);
        assertThat(updated.statusCode()).isEqualTo(200);

        try {
            var response = post("/api/recommendations", """
                    {
                      "city": "Đà Nẵng",
                      "budgetVnd": 89999,
                      "preferences": [
                        { "interest": "Biển", "weight": 5 },
                        { "interest": "Thiên nhiên", "weight": 2 }
                      ]
                    }
                    """);

            assertThat(response.statusCode()).isEqualTo(200);
            assertThat(response.body())
                    .contains("\"name\":\"Bảo tàng Điêu khắc Chăm\"")
                    .contains("\"visitMinutes\":75")
                    .contains("\"estimatedCostVnd\":15000");
            assertThat(response.body().indexOf("\"id\":\"museum\""))
                    .isLessThan(response.body().indexOf("\"id\":\"beach\""));
        } finally {
            putWithHeader("/api/attractions/museum", """
                    {
                      "cityId": "danang",
                      "name": "Bảo tàng Đà Nẵng",
                      "interestId": "culture",
                      "visitMinutes": 60,
                      "estimatedCostVnd": 50000
                    }
                    """);
        }
    }

    @Test
    void returnsEmptyStateWithReasonWhenNoAttractionMatchesCity() throws Exception {
        var response = post("/api/recommendations", """
                {
                  "city": "Huế",
                  "budgetVnd": 100000,
                  "preferences": [
                    { "interest": "Thiên nhiên", "weight": 4 }
                  ]
                }
                """);

        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.body())
                .contains("\"items\":[]")
                .contains("Không có điểm tham quan đang hoạt động tại thành phố đã chọn.");
    }

    @Test
    void rejectsBlankCityInvalidBudgetAndPreferenceWeightsWithFieldErrors() throws Exception {
        var response = post("/api/recommendations", """
                {
                  "city": "   ",
                  "budgetVnd": -1,
                  "preferences": [
                    { "interest": "Biển", "weight": 6 }
                  ]
                }
                """);

        assertThat(response.statusCode()).isEqualTo(400);
        assertThat(response.body())
                .contains("\"code\":\"INVALID_INPUT\"")
                .contains("\"city\"")
                .contains("\"budgetVnd\"")
                .contains("\"preferences[0].weight\"");
    }

    private HttpResponse<String> post(String path, String json) throws Exception {
        var request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
                .header("Content-Type", "application/json")
                .POST(BodyPublishers.ofString(json))
                .build();
        return client.send(request, HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<String> postWithHeader(String path, String json) throws Exception {
        var request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
                .header("Content-Type", "application/json")
                .header("X-TravelMate-Request", "1")
                .POST(BodyPublishers.ofString(json))
                .build();
        return client.send(request, HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<String> putWithHeader(String path, String json) throws Exception {
        var request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
                .header("Content-Type", "application/json")
                .header("X-TravelMate-Request", "1")
                .PUT(BodyPublishers.ofString(json))
                .build();
        return client.send(request, HttpResponse.BodyHandlers.ofString());
    }
}
