package vn.travelmate.adapter.in.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.HttpMethod.GET;
import static org.springframework.http.HttpMethod.POST;
import static org.springframework.http.HttpMethod.PUT;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpMethod;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.JsonNode;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "spring.datasource.url=jdbc:h2:mem:catalog_api_test",
        "travelmate.catalog.admin-token=catalog-test-token"
})
class CatalogApiTest {
    private static final String ADMIN = "/api/admin/catalog";
    private static final String DESTINATIONS = ADMIN + "/destinations";
    private static final String ATTRACTIONS = ADMIN + "/attractions";
    private static final String PUBLIC = "/api/attractions";
    private static final String ITINERARIES = "/api/itineraries";
    private static final String TOKEN_HEADER = "X-Catalog-Admin-Token";
    private static final String TOKEN = "catalog-test-token";

    @LocalServerPort
    int port;

    private RestClient client;

    @BeforeEach
    void connect() {
        client = RestClient.create("http://localhost:" + port);
    }

    @Test
    void restrictsCatalogManagementToAuthorizedRequests() {
        assertThat(call(GET, ADMIN, null, null).status()).isEqualTo(403);
        assertThat(call(POST, DESTINATIONS, Map.of("name", "Forbidden"), "wrong").status()).isEqualTo(403);
        assertThat(call(GET, ADMIN, null, TOKEN).status()).isEqualTo(200);
        assertThat(call(GET, PUBLIC, null, null).status()).isEqualTo(200);
    }

    @Test
    void editsAndDeactivatesBothEntryTypesWithoutBreakingExistingReferences() {
        String destination = create(DESTINATIONS, Map.of("name", "Huế"));
        assertThat(call(PUT, DESTINATIONS + "/" + destination, Map.of("name", "Thành phố Huế"),
                TOKEN).status()).isEqualTo(204);

        var details = attraction(destination, "Đại Nội");
        String attraction = create(ATTRACTIONS, details);
        details.put("name", "Hoàng thành Huế");
        details.put("visitMinutes", 90);
        String attractionPath = ATTRACTIONS + "/" + attraction;
        assertThat(call(PUT, attractionPath, details, TOKEN).status()).isEqualTo(204);
        assertThat(publicAttractionIds()).contains(attraction);
        assertThat(attractionIds("/api/suggestions?interest=vĂn HÓa")).contains(attraction);
        assertThat(attractionIds("/api/suggestions?interest=Ẩm thực")).doesNotContain(attraction);

        assertThat(call(POST, attractionPath + "/deactivate", null, TOKEN).status()).isEqualTo(204);
        assertThat(call(POST, attractionPath + "/deactivate", null, TOKEN).status()).isEqualTo(204);
        assertThat(call(PUT, attractionPath, details, TOKEN).status()).isEqualTo(204);
        assertThat(publicAttractionIds()).doesNotContain(attraction);
        assertThat(attractionIds("/api/suggestions?interest=Văn hóa")).doesNotContain(attraction);
        JsonNode resolved = publicAttraction(attraction);
        assertThat(resolved.path("name").asString()).isEqualTo("Hoàng thành Huế");
        assertThat(resolved.path("visitMinutes").asInt()).isEqualTo(90);
        assertThat(resolved.path("estimatedCostVnd").asInt()).isZero();

        String second = create(ATTRACTIONS, attraction(destination, "Cầu Trường Tiền"));
        assertThat(publicAttractionIds()).contains(second);
        assertThat(attractionIds("/api/suggestions")).contains(second);
        assertThat(call(POST, DESTINATIONS + "/" + destination + "/deactivate", null, TOKEN).status())
                .isEqualTo(204);
        assertThat(publicAttractionIds()).doesNotContain(second);
        assertThat(attractionIds("/api/suggestions")).doesNotContain(attraction, second);
        assertThat(publicAttraction(second).path("id").asString()).isEqualTo(second);
        assertThat(call(GET, PUBLIC + "/missing", null, null).status()).isEqualTo(404);

        JsonNode catalog = call(GET, ADMIN, null, TOKEN).body();
        JsonNode storedDestination = entry(catalog.path("destinations"), destination);
        assertThat(storedDestination.path("name").asString()).isEqualTo("Thành phố Huế");
        assertThat(storedDestination.path("active").asBoolean()).isFalse();
        assertThat(entry(catalog.path("attractions"), attraction).path("active").asBoolean()).isFalse();
        assertThat(entry(catalog.path("attractions"), second).path("active").asBoolean()).isTrue();
    }

    @Test
    void rejectsInvalidAttractionDetails() {
        assertThat(call(POST, DESTINATIONS, Map.of("name", " "), TOKEN).status()).isEqualTo(400);

        var valid = attraction("da-nang", "Bảo tàng");
        List<Map<String, Object>> invalidValues = List.of(
                Map.of("interest", " "),
                Map.of("visitMinutes", 0),
                Map.of("visitMinutes", -1),
                Map.of("visitMinutes", 1.5),
                Map.of("estimatedCostVnd", -1),
                Map.of("destinationId", "missing")
        );
        for (var overrides : invalidValues) {
            var invalid = new HashMap<>(valid);
            invalid.putAll(overrides);
            assertThat(call(POST, ATTRACTIONS, invalid, TOKEN).status())
                    .as("invalid fields %s", overrides)
                    .isEqualTo(400);
        }

        valid.remove("estimatedCostVnd");
        assertThat(call(POST, ATTRACTIONS, valid, TOKEN).status()).isEqualTo(400);
        assertThat(call(PUT, DESTINATIONS + "/missing", Map.of("name", "Unknown"), TOKEN).status())
                .isEqualTo(404);
    }

    @Test
    void reopensSavedItineraryAfterCatalogEditsAndDeactivation() {
        String destination = create(DESTINATIONS, Map.of("name", "Quảng Nam"));
        String first = create(ATTRACTIONS, attraction(destination, "Hội An"));
        String second = create(ATTRACTIONS, attraction(destination, "Mỹ Sơn"));
        Result saved = call(POST, ITINERARIES,
                Map.of("title", "Quảng Nam cuối tuần", "attractionIds", List.of(second, first)), null);
        assertThat(saved.status()).isEqualTo(201);
        String itineraryPath = ITINERARIES + "/" + saved.body().path("id").asString();

        var edited = attraction(destination, "Phố cổ Hội An");
        edited.put("visitMinutes", 90);
        assertThat(call(PUT, ATTRACTIONS + "/" + first, edited, TOKEN).status()).isEqualTo(204);
        assertThat(call(POST, ATTRACTIONS + "/" + first + "/deactivate", null, TOKEN).status()).isEqualTo(204);
        assertThat(attractionIds("/api/suggestions")).contains(second).doesNotContain(first);
        assertThat(call(POST, DESTINATIONS + "/" + destination + "/deactivate", null, TOKEN).status())
                .isEqualTo(204);
        assertThat(attractionIds("/api/suggestions")).doesNotContain(first, second);

        Result reopened = call(GET, itineraryPath, null, null);
        assertThat(reopened.status()).isEqualTo(200);
        assertThat(reopened.body()).isEqualTo(saved.body());
        assertThat(reopened.body().path("visits").get(0).path("attractionId").asString()).isEqualTo(second);
        JsonNode firstVisit = reopened.body().path("visits").get(1);
        assertThat(firstVisit.path("attractionId").asString()).isEqualTo(first);
        assertThat(firstVisit.path("name").asString()).isEqualTo("Hội An");
        assertThat(firstVisit.path("visitMinutes").asInt()).isEqualTo(60);
        assertThat(call(POST, ITINERARIES, Map.of("title", "Lịch mới", "attractionIds", List.of(first)), null)
                .status()).isEqualTo(409);
        assertThat(call(POST, ITINERARIES, Map.of("title", "Lịch mới", "attractionIds", List.of(second)), null)
                .status()).isEqualTo(409);
        assertThat(call(GET, ITINERARIES + "/missing", null, null).status()).isEqualTo(404);
    }

    @Test
    void rejectsInvalidItineraryInputs() {
        for (var payload : List.of(
                Map.of("title", "  ", "attractionIds", List.of("museum")),
                Map.of("title", "Lịch trống", "attractionIds", List.of()),
                Map.of("title", "Lịch trùng điểm", "attractionIds", List.of("museum", "museum")))) {
            assertThat(call(POST, ITINERARIES, payload, null).status()).isEqualTo(400);
        }
    }

    private String create(String path, Map<String, Object> input) {
        Result result = call(POST, path, input, TOKEN);
        assertThat(result.status()).isEqualTo(201);
        return result.body().path("id").asString();
    }

    private JsonNode publicAttraction(String id) {
        Result result = call(GET, PUBLIC + "/" + id, null, null);
        assertThat(result.status()).isEqualTo(200);
        return result.body();
    }

    private List<String> publicAttractionIds() {
        return attractionIds(PUBLIC);
    }

    private List<String> attractionIds(String path) {
        Result result = call(GET, path, null, null);
        assertThat(result.status()).isEqualTo(200);
        List<String> ids = new ArrayList<>();
        result.body().forEach(item -> ids.add(item.path("id").asString()));
        return ids;
    }

    private static JsonNode entry(JsonNode entries, String id) {
        for (JsonNode item : entries) {
            if (item.path("id").asString().equals(id)) {
                return item;
            }
        }
        throw new AssertionError("Missing catalog entry for ID " + id);
    }

    private static Map<String, Object> attraction(String destination, String name) {
        return new HashMap<>(Map.of(
                "destinationId", destination,
                "name", name,
                "interest", "Văn hóa",
                "visitMinutes", 60,
                "estimatedCostVnd", 0
        ));
    }

    private Result call(HttpMethod method, String path, Map<String, Object> input, String token) {
        var request = client.method(method).uri(path);
        if (input != null) {
            request.body(input);
        }
        if (token != null) {
            request.header(TOKEN_HEADER, token);
        }
        return request.exchange((sent, response) -> new Result(response.getStatusCode().value(),
                response.getHeaders().getContentType() == null ? null : response.bodyTo(JsonNode.class)));
    }

    private record Result(int status, JsonNode body) {}
}
