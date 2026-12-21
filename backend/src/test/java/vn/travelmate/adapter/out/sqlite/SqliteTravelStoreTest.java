package vn.travelmate.adapter.out.sqlite;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;
import java.util.List;
import vn.travelmate.domain.model.City;
import vn.travelmate.domain.model.Interest;
import vn.travelmate.domain.model.Attraction;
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

    @Test
    void reopeningPreservesCatalogEditsAndHiddenEntries() throws Exception {
        var source = dataSource(directory.resolve("catalog.sqlite3"));
        var samples = List.of(new Attraction("A", "Bảo tàng", new Interest("culture", "Văn hóa"), 45, 0, "danang"));
        var catalog = new SqliteCatalog(source, samples);
        var edited = new Attraction("A", "Bảo tàng", new Interest("culture", "Văn hóa"), 45, 50000, "danang");
        assertThat(catalog.saveAttraction(edited, false)).isTrue();
        assertThat(new SqliteCatalog(source, samples).findAll()).containsExactly(edited);
        assertThat(catalog.saveCity(new City("X", "Thành phố X"), true)).isTrue();
        assertThat(catalog.deactivateAttraction("A")).isTrue();
        assertThat(catalog.deactivateCity("X")).isTrue();
        var reopened = new SqliteCatalog(source, samples);
        assertThat(reopened.findAll()).isEmpty();
        assertThat(reopened.cities()).containsExactly(new City("danang", "Đà Nẵng"));
    }

    @Test
    void upgradesLegacyInterestNamesAndPreservesHiddenAttractions() throws Exception {
        var source = dataSource(directory.resolve("legacy.sqlite3"));
        try (var connection = source.getConnection(); var sql = connection.createStatement()) {
            sql.executeUpdate("CREATE TABLE cities(id TEXT PRIMARY KEY, name TEXT, active INTEGER DEFAULT 1)");
            sql.executeUpdate("INSERT INTO cities VALUES('X','Thành phố X',1)");
            sql.executeUpdate("""
                    CREATE TABLE attractions(id TEXT PRIMARY KEY, city_id TEXT REFERENCES cities(id),
                        name TEXT, interest TEXT, minutes INTEGER, fee INTEGER, active INTEGER DEFAULT 1)
                    """);
            sql.executeUpdate("""
                    INSERT INTO attractions VALUES
                    ('A','X','Bảo tàng','Văn hóa',45,0,1),
                    ('B','X','Chợ','Mua sắm',30,0,0)
                    """);
        }
        new SqliteCatalog(source, List.of());
        var reopened = new SqliteCatalog(source, List.of());
        assertThat(reopened.interests()).extracting(Interest::name)
                .containsExactlyInAnyOrder("Văn hóa", "Biển", "Thiên nhiên", "Ẩm thực", "Mua sắm");
        assertThat(reopened.findAll()).containsExactly(new Attraction("A", "Bảo tàng", new Interest("culture", "Văn hóa"), 45, 0, "X"));
        try (var connection = source.getConnection(); var sql = connection.createStatement()) {
            try (var rows = sql.executeQuery("SELECT active FROM attractions WHERE id='B'")) {
                assertThat(rows.next()).isTrue();
                assertThat(rows.getInt(1)).isZero();
            }
            try (var rows = sql.executeQuery("PRAGMA foreign_key_check")) {
                assertThat(rows.next()).isFalse();
            }
        }
    }

    private SQLiteDataSource dataSource(Path file) {
        var config = new SQLiteConfig();
        config.enforceForeignKeys(true);
        var dataSource = new SQLiteDataSource(config);
        dataSource.setUrl("jdbc:sqlite:" + file);
        return dataSource;
    }
}
