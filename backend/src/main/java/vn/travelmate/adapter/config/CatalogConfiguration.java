package vn.travelmate.adapter.config;

import java.sql.SQLException;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.sqlite.SQLiteDataSource;
import vn.travelmate.adapter.out.memory.InMemoryAttractionCatalog;
import vn.travelmate.adapter.out.sqlite.SqliteCatalog;
import vn.travelmate.adapter.out.sqlite.SqliteScheduleDataStore;
import vn.travelmate.application.port.in.CurrentSessionUseCase;
import vn.travelmate.application.port.in.ListAttractionsUseCase;
import vn.travelmate.application.port.in.ManageScheduleDataUseCase;
import vn.travelmate.application.port.out.AttractionCatalog;
import vn.travelmate.application.port.out.CatalogStore;
import vn.travelmate.application.port.out.ScheduleDataStore;
import vn.travelmate.application.service.ListAttractionsService;
import vn.travelmate.application.service.ManageCatalogService;
import vn.travelmate.application.service.ManageScheduleDataService;

@Configuration(proxyBeanMethods = false)
public class CatalogConfiguration {
    @Bean
    CatalogStore attractionCatalog(SQLiteDataSource source) throws SQLException {
        return new SqliteCatalog(source, new InMemoryAttractionCatalog().findAll());
    }

    @Bean
    ManageCatalogService manageCatalog(CatalogStore store, CurrentSessionUseCase sessions) {
        return new ManageCatalogService(store, sessions);
    }

    @Bean
    ListAttractionsUseCase listAttractionsUseCase(AttractionCatalog catalog) {
        return new ListAttractionsService(catalog);
    }

    @Bean
    ScheduleDataStore scheduleDataStore(SQLiteDataSource source, CatalogStore catalogStore) throws SQLException {
        return new SqliteScheduleDataStore(source);
    }

    @Bean
    ManageScheduleDataUseCase manageScheduleData(
            ScheduleDataStore store,
            CatalogStore catalog,
            CurrentSessionUseCase sessions
    ) {
        return new ManageScheduleDataService(store, catalog, sessions);
    }
}
