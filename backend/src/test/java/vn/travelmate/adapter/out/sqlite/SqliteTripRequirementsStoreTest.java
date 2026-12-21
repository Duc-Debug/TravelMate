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
        new SqliteAttractionCatalog(dataSource);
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
        new SqliteAttractionCatalog(dataSource);
        var store = new SqliteTripRequirementsStore(dataSource);

        assertThat(store.options().cities()).hasSize(2).anySatisfy(city -> {
            assertThat(city.id()).isEqualTo("hue");
            assertThat(city.departurePoints()).extracting(Selection::id)
                    .containsExactlyInAnyOrder("hue-station", "hue-south-terminal");
        }).anySatisfy(city -> {
            assertThat(city.id()).isEqualTo("da-nang");
            assertThat(city.departurePoints()).extracting(Selection::id)
                    .containsExactlyInAnyOrder("da-nang-station", "da-nang-airport");
        });

        try (var connection = dataSource.getConnection(); var statement = connection.createStatement()) {
            statement.executeUpdate("UPDATE cities SET active = 0 WHERE id = 'hue'");
        }
        assertThat(store.options().cities()).singleElement().satisfies(city ->
                assertThat(city.id()).isEqualTo("da-nang"));
    }

    private SQLiteDataSource dataSource() {
        var config = new SQLiteConfig();
        config.enforceForeignKeys(true);
        var dataSource = new SQLiteDataSource(config);
        dataSource.setUrl("jdbc:sqlite:" + directory.resolve("requirements.sqlite3"));
        return dataSource;
    }
}
