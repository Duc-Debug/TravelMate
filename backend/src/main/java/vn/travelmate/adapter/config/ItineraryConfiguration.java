package vn.travelmate.adapter.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import vn.travelmate.application.port.in.CheckItineraryUseCase;
import vn.travelmate.application.port.in.GenerateItineraryUseCase;
import vn.travelmate.application.port.in.GenerateSavedItineraryUseCase;
import vn.travelmate.application.port.in.RankAttractionsUseCase;
import vn.travelmate.application.port.in.TripRequirementsUseCase;
import vn.travelmate.application.port.out.CatalogStore;
import vn.travelmate.application.port.out.PlanningTravelLegs;
import vn.travelmate.adapter.out.memory.SamplePlanningTravelLegs;
import vn.travelmate.application.service.CheckItineraryService;
import vn.travelmate.application.service.GenerateItineraryService;
import vn.travelmate.application.service.GenerateSavedItineraryService;
import vn.travelmate.domain.policy.ItineraryInsertionPolicy;
import vn.travelmate.domain.policy.ItineraryViolationPolicy;

@Configuration(proxyBeanMethods = false)
public class ItineraryConfiguration {
    @Bean
    CheckItineraryUseCase checkItineraryUseCase() {
        return new CheckItineraryService(new ItineraryViolationPolicy());
    }

    @Bean
    GenerateItineraryUseCase generateItineraryUseCase() {
        return new GenerateItineraryService(new ItineraryInsertionPolicy(new ItineraryViolationPolicy()));
    }

    @Bean
    PlanningTravelLegs planningTravelLegs() {
        return new SamplePlanningTravelLegs();
    }

    @Bean
    GenerateSavedItineraryUseCase generateSavedItineraryUseCase(TripRequirementsUseCase trips,
            RankAttractionsUseCase ranking, CatalogStore catalog, PlanningTravelLegs legs, GenerateItineraryUseCase generator) {
        return new GenerateSavedItineraryService(trips, ranking, catalog, legs, generator);
    }
}
