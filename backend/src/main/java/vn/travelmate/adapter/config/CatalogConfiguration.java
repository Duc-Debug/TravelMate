package vn.travelmate.adapter.config;

import java.sql.SQLException;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.sqlite.SQLiteDataSource;
import vn.travelmate.adapter.out.sqlite.SqliteAttractionCatalog;
import vn.travelmate.application.port.in.CurrentSessionUseCase;
import vn.travelmate.application.port.in.ListAttractionsUseCase;
import vn.travelmate.application.port.in.UpdateAttractionUseCase;
import vn.travelmate.application.port.out.AttractionCatalog;
import vn.travelmate.application.service.ListAttractionsService;
import vn.travelmate.application.service.UpdateAttractionService;

@Configuration(proxyBeanMethods = false)
public class CatalogConfiguration {
    @Bean
    AttractionCatalog attractionCatalog(SQLiteDataSource dataSource) throws SQLException {
        return new SqliteAttractionCatalog(dataSource);
    }

    @Bean
    ListAttractionsUseCase listAttractionsUseCase(AttractionCatalog catalog) {
        return new ListAttractionsService(catalog);
    }

    @Bean
    UpdateAttractionUseCase updateAttraction(CurrentSessionUseCase sessions, AttractionCatalog catalog) {
        return new UpdateAttractionService(sessions, catalog);
    }
}
