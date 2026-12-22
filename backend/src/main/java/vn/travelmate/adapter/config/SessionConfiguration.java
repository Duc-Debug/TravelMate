package vn.travelmate.adapter.config;

import jakarta.servlet.http.HttpServletRequest;
import java.sql.SQLException;
import java.time.Clock;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.ScopedProxyMode;
import org.springframework.web.context.annotation.RequestScope;
import org.sqlite.SQLiteDataSource;
import vn.travelmate.adapter.out.security.ServletSessionStore;
import vn.travelmate.adapter.out.sqlite.SqliteTravelStore;
import vn.travelmate.application.port.in.CheckItineraryUseCase;
import vn.travelmate.application.port.in.CurrentSessionUseCase;
import vn.travelmate.application.port.in.GenerateItineraryUseCase;
import vn.travelmate.application.port.in.ListSavedTripsUseCase;
import vn.travelmate.application.port.in.ManageSavedTripUseCase;
import vn.travelmate.application.port.in.RankAttractionsUseCase;
import vn.travelmate.application.port.in.RegisterTravelerUseCase;
import vn.travelmate.application.port.in.SavedItineraryUseCase;
import vn.travelmate.application.port.out.AccountAuthenticator;
import vn.travelmate.application.port.out.SavedTripStore;
import vn.travelmate.application.port.out.SessionStore;
import vn.travelmate.application.port.out.TravelerAccountRegistration;
import vn.travelmate.application.port.out.TripPlanningCatalog;
import vn.travelmate.application.port.out.TripRequirementsStore;
import vn.travelmate.application.service.ListSavedTripsService;
import vn.travelmate.application.service.ManageSavedTripService;
import vn.travelmate.application.service.RegisterTravelerService;
import vn.travelmate.application.service.SavedItineraryService;
import vn.travelmate.application.service.SessionService;

@Configuration
public class SessionConfiguration {
    @Bean
    SqliteTravelStore sqliteTravelStore(
            SQLiteDataSource dataSource,
            @Value("${travelmate.demo.enabled}") boolean demoEnabled,
            @Value("${travelmate.demo.traveler-password}") String travelerPassword,
            @Value("${travelmate.demo.administrator-password}") String administratorPassword) throws SQLException {
        var store = new SqliteTravelStore(dataSource);
        if (demoEnabled) {
            store.seedDemo(travelerPassword, administratorPassword);
        }
        return store;
    }

    @Bean
    Clock sessionClock() {
        return Clock.systemUTC();
    }

    @Bean
    @RequestScope(proxyMode = ScopedProxyMode.INTERFACES)
    SessionStore sessionStore(HttpServletRequest request, @Value("${travelmate.session.lifetime}") Duration lifetime) {
        return new ServletSessionStore(request, lifetime);
    }

    @Bean
    SessionService sessionService(AccountAuthenticator accounts, SessionStore sessions, Clock clock,
                                  @Value("${travelmate.session.lifetime}") Duration lifetime) {
        return new SessionService(accounts, sessions, clock, lifetime);
    }

    @Bean
    RegisterTravelerUseCase registerTraveler(CurrentSessionUseCase sessions, TravelerAccountRegistration accounts) {
        return new RegisterTravelerService(sessions, accounts);
    }

    @Bean
    ListSavedTripsUseCase listSavedTrips(CurrentSessionUseCase sessions, SavedTripStore trips) {
        return new ListSavedTripsService(sessions, trips);
    }

    @Bean
    ManageSavedTripUseCase manageSavedTrip(CurrentSessionUseCase sessions, SavedTripStore trips) {
        return new ManageSavedTripService(sessions, trips);
    }

    @Bean
    SavedItineraryUseCase savedItinerary(CurrentSessionUseCase sessions, SavedTripStore trips, CheckItineraryUseCase checker,
                                         GenerateItineraryUseCase generator, RankAttractionsUseCase ranking,
                                         TripRequirementsStore requirements, TripPlanningCatalog catalog) {
        return new SavedItineraryService(sessions, trips, checker, generator, ranking, requirements, catalog);
    }
}
