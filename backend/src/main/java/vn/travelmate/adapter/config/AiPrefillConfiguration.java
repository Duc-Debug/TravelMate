package vn.travelmate.adapter.config;

import java.net.http.HttpClient;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import tools.jackson.databind.ObjectMapper;
import vn.travelmate.application.port.in.PrefillTripRequirementsUseCase;
import vn.travelmate.application.port.in.TripRequirementsUseCase;
import vn.travelmate.adapter.out.ai.ChatCompletionsTripRequirementsExtractor;
import vn.travelmate.application.port.out.TripRequirementsExtractor;
import vn.travelmate.application.service.PrefillTripRequirementsService;
import vn.travelmate.domain.policy.TripPrefillPolicy;

@Configuration(proxyBeanMethods = false)
public class AiPrefillConfiguration {
    @Bean
    TripRequirementsExtractor tripRequirementsExtractor(
            @Value("${travelmate.ai.endpoint}") String endpoint,
            @Value("${travelmate.ai.api-key}") String apiKey,
            @Value("${travelmate.ai.model}") String model,
            @Value("${travelmate.ai.timeout}") Duration timeout,
            ObjectMapper mapper) {
        var client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
        return new ChatCompletionsTripRequirementsExtractor(client, mapper, endpoint, apiKey, model, timeout);
    }

    @Bean
    PrefillTripRequirementsUseCase prefillTripRequirements(TripRequirementsUseCase trips, TripRequirementsExtractor extractor) {
        return new PrefillTripRequirementsService(trips, extractor, new TripPrefillPolicy());
    }
}
