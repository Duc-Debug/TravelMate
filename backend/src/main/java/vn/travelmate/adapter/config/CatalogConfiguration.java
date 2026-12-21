package vn.travelmate.adapter.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.simple.JdbcClient;
import vn.travelmate.adapter.out.jdbc.JdbcAttractionCatalog;
import vn.travelmate.application.port.in.ListAttractionsUseCase;
import vn.travelmate.application.port.in.ManageCatalogUseCase;
import vn.travelmate.application.port.out.AttractionCatalog;
import vn.travelmate.application.service.ListAttractionsService;
import vn.travelmate.application.service.ManageCatalogService;

@Configuration(proxyBeanMethods = false)
public class CatalogConfiguration {
    @Bean
    AttractionCatalog attractionCatalog(JdbcClient jdbc) {
        return new JdbcAttractionCatalog(jdbc);
    }

    @Bean
    ListAttractionsUseCase listAttractionsUseCase(AttractionCatalog catalog) {
        return new ListAttractionsService(catalog);
    }

    @Bean
    ManageCatalogUseCase manageCatalogUseCase(AttractionCatalog catalog) {
        return new ManageCatalogService(catalog);
    }
}
