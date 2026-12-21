package vn.travelmate.adapter.out.sqlite;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.sqlite.SQLiteConfig;
import org.sqlite.SQLiteDataSource;
import vn.travelmate.adapter.out.memory.InMemoryAttractionCatalog;
import vn.travelmate.domain.model.TripRequirements;
import vn.travelmate.domain.model.TripRequirements.Day;
import vn.travelmate.domain.model.TripPlanningOptions.Selection;

class SqliteTripRequirementsStoreTest {
    @TempDir
    Path directory;

    @Test
    void reopensAllRequirementsAfterStoreReinitialization() throws Exception {
        var dataSource = dataSource();
        var accounts = new SqliteTravelStore(dataSource);
        accounts.createTraveler("owner@example.test", "test-password");
        accounts.createTraveler("other@example.test", "other-password");
        new SqliteCatalog(dataSource, new InMemoryAttractionCatalog().findAll());
        var store = new SqliteTripRequirementsStore(dataSource);
        var start = LocalDate.of(2027, 6, 1);
        var requirements = new TripRequirements("hue", start, start.plusDays(1), List.of(
                new Day(start, "hue-station", LocalTime.of(8, 0), LocalTime.NOON),
                new Day(start.plusDays(1), "hue-south-terminal", LocalTime.of(9, 0), LocalTime.of(15, 0))),
                Map.of("culture", 5, "food", 1), 0L);
        long id = store.create("owner@example.test", requirements).orElseThrow();

        var reopened = new SqliteTripRequirementsStore(dataSource());
        assertThat(reopened.findOwnedBy("owner@example.test", id)).hasValueSatisfying(saved -> {
            assertThat(saved.requirements()).isEqualTo(requirements);
            assertThat(saved.cityName()).isEqualTo("Huế");
            assertThat(saved.departurePointNames()).containsOnlyKeys("hue-station", "hue-south-terminal");
        });
        assertThat(reopened.findAllOwnedBy("owner@example.test")).singleElement().satisfies(summary -> {
            assertThat(summary.id()).isEqualTo(id);
            assertThat(summary.budgetVnd()).isZero();
        });
        assertThat(reopened.findOwnedBy("other@example.test", id)).isEmpty();
        assertThat(reopened.findAllOwnedBy("other@example.test")).isEmpty();
    }

    @Test
    void groupsDeparturePointsByActiveCity() throws Exception {
        var dataSource = dataSource();
        new SqliteCatalog(dataSource, new InMemoryAttractionCatalog().findAll());
        var store = new SqliteTripRequirementsStore(dataSource);

        assertThat(store.options().cities()).hasSize(2).anySatisfy(city -> {
            assertThat(city.id()).isEqualTo("hue");
            assertThat(city.departurePoints()).extracting(Selection::id)
                    .containsExactlyInAnyOrder("hue-station", "hue-south-terminal");
        }).anySatisfy(city -> {
            assertThat(city.id()).isEqualTo("danang");
            assertThat(city.departurePoints()).extracting(Selection::id)
                    .containsExactlyInAnyOrder("da-nang-station", "da-nang-airport");
        });

        try (var connection = dataSource.getConnection(); var statement = connection.createStatement()) {
            statement.executeUpdate("UPDATE cities SET active = 0 WHERE id = 'hue'");
        }
        assertThat(store.options().cities()).singleElement().satisfies(city ->
                assertThat(city.id()).isEqualTo("danang"));
    }

    @Test
    void upgradesPreviousTripAndCatalogDataTogether() throws Exception {
        var dataSource = dataSource();
        new SqliteTravelStore(dataSource).createTraveler("owner@example.test", "test-password");
        try (var connection = dataSource.getConnection(); var sql = connection.createStatement()) {
            sql.executeUpdate("CREATE TABLE cities(id TEXT PRIMARY KEY, name TEXT NOT NULL, active INTEGER NOT NULL DEFAULT 1)");
            sql.executeUpdate("INSERT INTO cities VALUES ('da-nang','Đà Nẵng',1), ('danang','Đà Nẵng',1)");
            sql.executeUpdate("""
                    CREATE TABLE attractions(id TEXT PRIMARY KEY, city_id TEXT REFERENCES cities(id), name TEXT,
                        interest TEXT, visit_minutes INTEGER, estimated_cost_vnd INTEGER, display_order INTEGER)
                    """);
            sql.executeUpdate("INSERT INTO attractions VALUES ('A','da-nang','Bảo tàng','Văn hóa',60,50000,1), ('B','da-nang','Chợ','Ẩm thực',45,0,2)");
            sql.executeUpdate("CREATE TABLE travel_legs(from_attraction_id TEXT REFERENCES attractions(id), to_attraction_id TEXT REFERENCES attractions(id), travel_minutes INTEGER)");
            sql.executeUpdate("INSERT INTO travel_legs VALUES ('A','B',10)");
        }
        var previous = new SqliteTripRequirementsStore(dataSource);
        try (var connection = dataSource.getConnection(); var sql = connection.createStatement()) {
            sql.executeUpdate("UPDATE trip_departure_points SET city_id='da-nang' WHERE city_id='danang'");
            sql.executeUpdate("UPDATE start_points SET city_id='da-nang' WHERE city_id='danang'");
            sql.executeUpdate("DELETE FROM cities WHERE id='danang'");
        }
        var start = LocalDate.of(2027, 6, 1);
        var requirements = new TripRequirements("da-nang", start, start,
                List.of(new Day(start, "da-nang-station", LocalTime.of(8, 0), LocalTime.NOON)), Map.of("culture", 5), 0L);
        long id = previous.create("owner@example.test", requirements).orElseThrow();

        var catalog = new SqliteCatalog(dataSource, List.of());
        var schedules = new SqliteScheduleDataStore(dataSource);
        var reopened = new SqliteTripRequirementsStore(dataSource);
        assertThat(catalog.findAll()).hasSize(2).allSatisfy(attraction -> assertThat(attraction.cityId()).isEqualTo("danang"));
        assertThat(reopened.findOwnedBy("owner@example.test", id)).hasValueSatisfying(saved -> {
            assertThat(saved.requirements().cityId()).isEqualTo("danang");
            assertThat(saved.requirements().days()).isEqualTo(requirements.days());
            assertThat(saved.requirements().interests()).isEqualTo(requirements.interests());
            assertThat(saved.requirements().budgetVnd()).isZero();
        });
        try (var connection = dataSource.getConnection(); var sql = connection.createStatement()) {
            try (var rows = sql.executeQuery("SELECT minutes FROM travel_legs WHERE from_id='A' AND to_attraction_id='B'")) {
                assertThat(rows.next()).isTrue();
                assertThat(rows.getInt(1)).isEqualTo(10);
            }
            try (var rows = sql.executeQuery("PRAGMA foreign_key_check")) {
                assertThat(rows.next()).isFalse();
            }
        }
    }

    private SQLiteDataSource dataSource() {
        var config = new SQLiteConfig();
        config.enforceForeignKeys(true);
        var dataSource = new SQLiteDataSource(config);
        dataSource.setUrl("jdbc:sqlite:" + directory.resolve("requirements.sqlite3"));
        return dataSource;
    }
}
