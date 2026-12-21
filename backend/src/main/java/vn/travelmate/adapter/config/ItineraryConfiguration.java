package vn.travelmate.adapter.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import vn.travelmate.application.port.in.CheckItineraryUseCase;
import vn.travelmate.application.port.in.GenerateItineraryUseCase;
import vn.travelmate.application.service.CheckItineraryService;
import vn.travelmate.application.service.GenerateItineraryService;
import vn.travelmate.domain.policy.InsertionPlannerStrategy;
import vn.travelmate.domain.policy.ItineraryViolationPolicy;

@Configuration(proxyBeanMethods = false)
public class ItineraryConfiguration {
    @Bean
    CheckItineraryUseCase checkItineraryUseCase() {
        return new CheckItineraryService(new ItineraryViolationPolicy());
    }

    @Bean
    GenerateItineraryUseCase generateItineraryUseCase() {
        return new GenerateItineraryService(new InsertionPlannerStrategy(new ItineraryViolationPolicy()));
    }
}
