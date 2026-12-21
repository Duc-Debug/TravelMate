package vn.travelmate.adapter.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.support.TransactionOperations;
import vn.travelmate.adapter.out.jdbc.JdbcItineraryStore;
import vn.travelmate.application.port.in.ListAttractionsUseCase;
import vn.travelmate.application.port.in.SavedItineraryUseCase;
import vn.travelmate.application.port.out.ItineraryStore;
import vn.travelmate.application.service.SavedItineraryService;

@Configuration(proxyBeanMethods = false)
class ItineraryConfiguration {
    @Bean
    ItineraryStore itineraryStore(JdbcClient jdbc, TransactionOperations transactions) {
        return new JdbcItineraryStore(jdbc, transactions);
    }

    @Bean
    SavedItineraryUseCase savedItineraryUseCase(ItineraryStore store, ListAttractionsUseCase catalog) {
        return new SavedItineraryService(store, catalog);
    }
}
