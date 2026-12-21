package vn.travelmate.adapter.out.sqlite;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.sqlite.SQLiteConfig;
import org.sqlite.SQLiteDataSource;
import vn.travelmate.domain.model.AccountIdentity.Role;
import vn.travelmate.domain.model.ItineraryCheck.PlanDay;
import vn.travelmate.domain.model.ItineraryCheck.Visit;

class SqliteTravelStoreTest {
    @TempDir
    Path directory;

    @Test
    void reopeningAndSeedingAgainPreservesExistingAccountsAndTrips() throws Exception {
        var database = directory.resolve("travelmate.sqlite3");
        var travelerPassword = UUID.randomUUID().toString();
        var administratorPassword = UUID.randomUUID().toString();
        var dataSource = dataSource(database);
        new SqliteTravelStore(dataSource).seedDemo(travelerPassword, administratorPassword);

        try (var connection = dataSource.getConnection(); var statement = connection.createStatement()) {
            statement.executeUpdate("UPDATE saved_trips SET itinerary = 'Lịch đã lưu' WHERE id = 1");
        }

        var reopened = new SqliteTravelStore(dataSource(database));
        reopened.seedDemo(UUID.randomUUID().toString(), administratorPassword);
        assertThat(reopened.authenticate("traveler@example.test", travelerPassword)).hasValueSatisfying(
                identity -> assertThat(identity.role()).isEqualTo(Role.TRAVELER));
        assertThat(reopened.findByOwner("traveler@example.test")).singleElement().satisfies(
                trip -> assertThat(trip.itinerary()).isEqualTo("Lịch đã lưu"));
        assertThat(reopened.findByOwner("admin@example.test")).isEmpty();
    }

    @Test
    void keepsStructuredEditsAcrossReopenAndDoesNotOverwriteLegacyTrips() throws Exception {
        var database = directory.resolve("draft.sqlite3");
        var dataSource = dataSource(database);
        var store = new SqliteTravelStore(dataSource);
        store.seedDemo("traveler-test", "admin-test");
        try (var connection = dataSource.getConnection(); var statement = connection.createStatement()) {
            statement.executeUpdate("""
                    INSERT INTO saved_trips (id, owner_email, title, trip_date, itinerary)
                    VALUES (2, 'traveler@example.test', 'Chuyến cũ', '2027-05-01', 'Văn bản cũ')
                    """);
        }
        var original = store.findItinerary("traveler@example.test", 1).orElseThrow();
        var changed = List.of(new PlanDay(LocalDate.of(2027, 6, 5), List.of(new Visit("museum", 615))));
        assertThat(store.updateItinerary("admin@example.test", 1, original.revision(), changed, "Sai chủ")).isFalse();
        assertThat(store.updateItinerary("traveler@example.test", 1, original.revision(), changed, "10:15 · Bảo tàng"))
                .isTrue();
        assertThat(store.updateItinerary("traveler@example.test", 1, original.revision(), List.of(), "Cũ"))
                .isFalse();

        var reopened = new SqliteTravelStore(dataSource(database));
        reopened.seedDemo("traveler-test", "admin-test");
        assertThat(reopened.findItinerary("traveler@example.test", 1)).hasValueSatisfying(draft -> {
            assertThat(draft.plan()).isEqualTo(changed);
            assertThat(draft.revision()).isEqualTo(1);
            assertThat(draft.rules()).isEqualTo(original.rules());
        });
        assertThat(reopened.findByOwner("traveler@example.test")).extracting(trip -> trip.itinerary())
                .containsExactly("Văn bản cũ", "10:15 · Bảo tàng");
        assertThat(reopened.findItinerary("traveler@example.test", 2)).isEmpty();
    }

    @Test
    void upgradesAnExistingDemoTripOnStartupWithoutSeedingAgain() throws Exception {
        var dataSource = dataSource(directory.resolve("legacy.sqlite3"));
        new SqliteTravelStore(dataSource).seedDemo("traveler-test", "admin-test");
        try (var connection = dataSource.getConnection(); var statement = connection.createStatement()) {
            statement.executeUpdate("DROP TABLE saved_trip_itineraries");
        }
        var reopened = new SqliteTravelStore(dataSource);
        assertThat(reopened.findItinerary("traveler@example.test", 1))
                .hasValueSatisfying(draft -> assertThat(draft.plan()).isEqualTo(DemoSavedItinerary.PLAN));
    }

    private SQLiteDataSource dataSource(Path file) {
        var config = new SQLiteConfig();
        config.enforceForeignKeys(true);
        var dataSource = new SQLiteDataSource(config);
        dataSource.setUrl("jdbc:sqlite:" + file);
        return dataSource;
    }
}
