package vn.travelmate.adapter.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import vn.travelmate.adapter.out.memory.InMemoryAttractionCatalog;
import vn.travelmate.application.port.in.ListAttractionsUseCase;
import vn.travelmate.application.port.out.AttractionCatalog;
import vn.travelmate.application.service.ListAttractionsService;

@Configuration(proxyBeanMethods = false)
public class CatalogConfiguration {
    @Bean
    AttractionCatalog attractionCatalog() {
        return new InMemoryAttractionCatalog();
    }

    @Bean
    ListAttractionsUseCase listAttractionsUseCase(AttractionCatalog catalog) {
        return new ListAttractionsService(catalog);
    }
}
