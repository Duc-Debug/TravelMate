package vn.travelmate.adapter.out.sqlite;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.sqlite.SQLiteConfig;
import org.sqlite.SQLiteDataSource;
import vn.travelmate.domain.model.Attraction;

class SqliteAttractionCatalogTest {
    @TempDir
    Path databaseDirectory;

    @Test
    void reopeningTheDatabasePreservesExistingAttractionsAndKeepsSeedOrder() throws Exception {
        var config = new SQLiteConfig();
        config.enforceForeignKeys(true);
        var dataSource = new SQLiteDataSource(config);
        dataSource.setUrl("jdbc:sqlite:" + databaseDirectory.resolve("catalog.sqlite3"));

        var initialCatalog = new SqliteAttractionCatalog(dataSource);
        assertThat(initialCatalog.findAll()).extracting(Attraction::id)
                .containsExactly("museum", "market", "beach");

        try (var connection = dataSource.getConnection();
             var statement = connection.prepareStatement("UPDATE attractions SET estimated_cost_vnd = ? WHERE id = ?")) {
            statement.setInt(1, 65000);
            statement.setString(2, "museum");
            assertThat(statement.executeUpdate()).isEqualTo(1);
        }

        var reopened = new SqliteAttractionCatalog(dataSource).findAll();
        assertThat(reopened).extracting(Attraction::id).containsExactly("museum", "market", "beach");
        assertThat(reopened.getFirst().estimatedCostVnd()).isEqualTo(65000);
    }
}
