package vn.travelmate.adapter.out.ai;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;
import vn.travelmate.application.exception.AiPrefillException;
import vn.travelmate.application.exception.AiPrefillException.Reason;
import vn.travelmate.domain.model.TripPlanningOptions;

class ChatCompletionsTripRequirementsExtractorTest {
    private final ObjectMapper json = new ObjectMapper();
    private final TripPlanningOptions options = new TripPlanningOptions(List.of(), List.of());

    @Test
    void sendsOnlyDescriptionAndCatalogAndParsesStructuredResponse() throws Exception {
        var captured = new AtomicReference<String>();
        var response = json.writeValueAsString(Map.of("choices", List.of(Map.of("finish_reason", "stop",
                "message", Map.of("content", """
                        {"cityId":"hue","startDate":null,"endDate":null,"budgetVnd":"800000","days":null,
                         "interests":[{"id":"culture","weight":null}]}
                        """)))));
        var server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/chat/completions", exchange -> {
            captured.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            byte[] bytes = response.getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(200, bytes.length);
            try (var output = exchange.getResponseBody()) { output.write(bytes); }
        });
        server.start();
        try {
            var extractor = extractor("http://127.0.0.1:" + server.getAddress().getPort() + "/chat/completions", "local-test-key");
            var result = extractor.extract("Đi Huế với 800 nghìn", options);
            assertThat(result.cityId()).isEqualTo("hue");
            assertThat(result.budgetVnd()).isEqualTo("800000");
            assertThat(result.startDate()).isNull();
            assertThat(result.interests()).singleElement().satisfies(interest -> {
                assertThat(interest.id()).isEqualTo("culture");
                assertThat(interest.weight()).isNull();
            });
            assertThat(captured.get()).contains("Đi Huế với 800 nghìn", "json_object", "catalog").doesNotContain("local-test-key");
        } finally {
            server.stop(0);
        }
    }

    @Test
    void failsSafelyWithoutConfiguredKey() {
        assertThatThrownBy(() -> extractor("http://127.0.0.1:1/chat/completions", "").extract("Đi Huế", options))
                .isInstanceOfSatisfying(AiPrefillException.class, error -> assertThat(error.reason()).isEqualTo(Reason.NOT_CONFIGURED));
    }

    @Test
    void rejectsMalformedAndIncompleteProviderResponses() throws Exception {
        var body = new AtomicReference<>("{invalid");
        var server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/chat/completions", exchange -> {
            exchange.getRequestBody().readAllBytes();
            byte[] bytes = body.get().getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(200, bytes.length);
            try (var output = exchange.getResponseBody()) { output.write(bytes); }
        });
        server.start();
        try {
            var extractor = extractor("http://127.0.0.1:" + server.getAddress().getPort() + "/chat/completions", "local-test-key");
            assertThatThrownBy(() -> extractor.extract("Đi Huế", options))
                    .isInstanceOfSatisfying(AiPrefillException.class, error -> assertThat(error.reason()).isEqualTo(Reason.INVALID_RESPONSE));
            body.set(json.writeValueAsString(Map.of("choices", List.of(Map.of("finish_reason", "length",
                    "message", Map.of("content", "{}"))))));
            assertThatThrownBy(() -> extractor.extract("Đi Huế", options))
                    .isInstanceOfSatisfying(AiPrefillException.class, error -> assertThat(error.reason()).isEqualTo(Reason.INVALID_RESPONSE));
            body.set(json.writeValueAsString(Map.of("choices", List.of(Map.of("finish_reason", "stop",
                    "message", Map.of("content", "{\"cityId\":\"hue\"}"))))));
            assertThatThrownBy(() -> extractor.extract("Đi Huế", options))
                    .isInstanceOfSatisfying(AiPrefillException.class, error -> assertThat(error.reason()).isEqualTo(Reason.INVALID_RESPONSE));
        } finally {
            server.stop(0);
        }
    }

    @Test
    void mapsRequestTimeoutWithoutLeakingProviderData() throws Exception {
        var server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/chat/completions", exchange -> {
            exchange.getRequestBody().readAllBytes();
            try { Thread.sleep(1000); }
            catch (InterruptedException exception) { Thread.currentThread().interrupt(); }
            finally { exchange.close(); }
        });
        server.start();
        try {
            var extractor = new ChatCompletionsTripRequirementsExtractor(HttpClient.newHttpClient(), json,
                    "http://127.0.0.1:" + server.getAddress().getPort() + "/chat/completions", "local-test-key",
                    "test-model", Duration.ofMillis(200));
            assertThatThrownBy(() -> extractor.extract("Đi Huế", options))
                    .isInstanceOfSatisfying(AiPrefillException.class, error -> {
                        assertThat(error.reason()).isEqualTo(Reason.TIMEOUT);
                        assertThat(error.getMessage()).doesNotContain("local-test-key");
                    });
        } finally {
            server.stop(0);
        }
    }

    private ChatCompletionsTripRequirementsExtractor extractor(String endpoint, String key) {
        return new ChatCompletionsTripRequirementsExtractor(HttpClient.newHttpClient(), json, endpoint, key,
                "test-model", Duration.ofSeconds(2));
    }
}
