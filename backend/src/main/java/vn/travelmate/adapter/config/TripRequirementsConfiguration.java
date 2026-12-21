package vn.travelmate.adapter.config;

import java.sql.SQLException;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.DependsOn;
import org.sqlite.SQLiteDataSource;
import vn.travelmate.adapter.out.sqlite.SqliteTripRequirementsStore;
import vn.travelmate.application.port.in.CurrentSessionUseCase;
import vn.travelmate.application.port.in.TripRequirementsUseCase;
import vn.travelmate.application.port.out.TripPlanningCatalog;
import vn.travelmate.application.port.out.TripRequirementsStore;
import vn.travelmate.application.service.TripRequirementsService;

@Configuration(proxyBeanMethods = false)
public class TripRequirementsConfiguration {
    @Bean
    @DependsOn("attractionCatalog")
    SqliteTripRequirementsStore tripRequirementsStore(SQLiteDataSource dataSource) throws SQLException {
        return new SqliteTripRequirementsStore(dataSource);
    }

    @Bean
    TripRequirementsUseCase tripRequirements(CurrentSessionUseCase sessions, TripPlanningCatalog catalog,
                                             TripRequirementsStore store) {
        return new TripRequirementsService(sessions, catalog, store);
    }
}
