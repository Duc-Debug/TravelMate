package vn.travelmate.adapter.config;

import java.sql.SQLException;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.DependsOn;
import org.sqlite.SQLiteDataSource;
import vn.travelmate.adapter.out.sqlite.SqliteTripRequirementsStore;
import vn.travelmate.application.port.in.CheckItineraryUseCase;
import vn.travelmate.application.port.in.CurrentSessionUseCase;
import vn.travelmate.application.port.in.TripRequirementsUseCase;
import vn.travelmate.application.port.out.TripPlanningCatalog;
import vn.travelmate.application.port.out.TripRequirementsStore;
import vn.travelmate.application.port.out.CatalogStore;
import vn.travelmate.application.port.out.SavedTripStore;
import vn.travelmate.application.port.out.ScheduleDataStore;
import vn.travelmate.application.service.TripRequirementsService;

@Configuration(proxyBeanMethods = false)
public class TripRequirementsConfiguration {
    @Bean
    @DependsOn({"scheduleDataStore", "sqliteTravelStore"})
    SqliteTripRequirementsStore tripRequirementsStore(SQLiteDataSource dataSource) throws SQLException {
        return new SqliteTripRequirementsStore(dataSource);
    }

    @Bean
    TripRequirementsUseCase tripRequirements(CurrentSessionUseCase sessions, TripPlanningCatalog catalog,
                                             TripRequirementsStore store, SavedTripStore drafts,
                                             CheckItineraryUseCase checker, CatalogStore attractions,
                                             ScheduleDataStore schedule) {
        return new TripRequirementsService(sessions, catalog, store, drafts, checker, attractions, schedule);
    }
}
