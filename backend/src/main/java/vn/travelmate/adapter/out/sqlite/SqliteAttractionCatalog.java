package vn.travelmate.adapter.out.sqlite;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import org.sqlite.SQLiteDataSource;
import vn.travelmate.application.port.out.AttractionCatalog;
import vn.travelmate.domain.model.Attraction;

public final class SqliteAttractionCatalog implements AttractionCatalog {
    private final SQLiteDataSource dataSource;

    public SqliteAttractionCatalog(SQLiteDataSource dataSource) throws SQLException {
        this.dataSource = dataSource;
        try (var connection = dataSource.getConnection()) {
            connection.setAutoCommit(false);
            try (var statement = connection.createStatement()) {
                statement.executeUpdate("""
                        CREATE TABLE IF NOT EXISTS cities (
                            id TEXT PRIMARY KEY NOT NULL,
                            name TEXT NOT NULL
                        )
                        """);
                statement.executeUpdate("""
                        CREATE TABLE IF NOT EXISTS attractions (
                            id TEXT PRIMARY KEY NOT NULL,
                            city_id TEXT NOT NULL REFERENCES cities(id),
                            name TEXT NOT NULL,
                            interest TEXT NOT NULL,
                            visit_minutes INTEGER NOT NULL CHECK (visit_minutes > 0),
                            estimated_cost_vnd INTEGER NOT NULL CHECK (estimated_cost_vnd >= 0),
                            display_order INTEGER NOT NULL DEFAULT 0
                        )
                        """);
                statement.executeUpdate("""
                        CREATE TABLE IF NOT EXISTS travel_legs (
                            from_attraction_id TEXT NOT NULL REFERENCES attractions(id),
                            to_attraction_id TEXT NOT NULL REFERENCES attractions(id),
                            travel_minutes INTEGER NOT NULL CHECK (travel_minutes >= 0),
                            PRIMARY KEY (from_attraction_id, to_attraction_id),
                            CHECK (from_attraction_id <> to_attraction_id)
                        )
                        """);
                statement.executeUpdate("""
                        INSERT INTO cities (id, name) VALUES ('da-nang', 'Đà Nẵng')
                        ON CONFLICT(id) DO NOTHING
                        """);
                statement.executeUpdate("""
                        INSERT INTO attractions (id, city_id, name, interest, visit_minutes, estimated_cost_vnd, display_order)
                        VALUES
                            ('museum', 'da-nang', 'Bảo tàng Đà Nẵng', 'Văn hóa', 60, 50000, 1),
                            ('market', 'da-nang', 'Chợ Cồn', 'Ẩm thực', 45, 0, 2),
                            ('beach', 'da-nang', 'Bãi biển Mỹ Khê', 'Thiên nhiên', 60, 0, 3)
                        ON CONFLICT(id) DO NOTHING
                        """);
                statement.executeUpdate("""
                        INSERT INTO travel_legs (from_attraction_id, to_attraction_id, travel_minutes)
                        VALUES ('museum', 'market', 10)
                        ON CONFLICT(from_attraction_id, to_attraction_id) DO NOTHING
                        """);
                connection.commit();
            } catch (SQLException exception) {
                connection.rollback();
                throw exception;
            }
        }
    }

    @Override
    public boolean replace(Attraction attraction) {
        try (var connection = dataSource.getConnection();
             var statement = connection.prepareStatement("""
                     UPDATE attractions
                     SET name = ?, interest = ?, visit_minutes = ?, estimated_cost_vnd = ?
                     WHERE id = ?
                     """)) {
            statement.setString(1, attraction.name());
            statement.setString(2, attraction.interest());
            statement.setInt(3, attraction.visitMinutes());
            statement.setInt(4, attraction.estimatedCostVnd());
            statement.setString(5, attraction.id());
            return statement.executeUpdate() == 1;
        } catch (SQLException exception) {
            throw new IllegalStateException("Attraction catalog storage unavailable", exception);
        }
    }

    @Override
    public List<Attraction> findAll() {
        try (var connection = dataSource.getConnection();
             var statement = connection.prepareStatement("""
                     SELECT id, name, interest, visit_minutes, estimated_cost_vnd
                     FROM attractions ORDER BY city_id, display_order, id
                     """);
             var result = statement.executeQuery()) {
            var attractions = new ArrayList<Attraction>();
            while (result.next()) {
                attractions.add(new Attraction(result.getString("id"), result.getString("name"),
                        result.getString("interest"), result.getInt("visit_minutes"),
                        result.getInt("estimated_cost_vnd")));
            }
            return List.copyOf(attractions);
        } catch (SQLException exception) {
            throw new IllegalStateException("Attraction catalog storage unavailable", exception);
        }
    }
}
