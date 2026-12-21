package vn.travelmate.adapter.out.sqlite;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.sqlite.SQLiteConfig;
import org.sqlite.SQLiteDataSource;
import vn.travelmate.domain.model.AccountIdentity.Role;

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

    private SQLiteDataSource dataSource(Path file) {
        var config = new SQLiteConfig();
        config.enforceForeignKeys(true);
        var dataSource = new SQLiteDataSource(config);
        dataSource.setUrl("jdbc:sqlite:" + file);
        return dataSource;
    }
}
