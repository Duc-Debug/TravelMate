package vn.travelmate.adapter.out.sqlite;

import java.sql.Connection;
import java.sql.ResultSet;
import vn.travelmate.adapter.out.memory.InMemoryAttractionCatalog;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import javax.sql.DataSource;
import vn.travelmate.application.port.out.CatalogStore;
import vn.travelmate.domain.model.Attraction;
import vn.travelmate.domain.model.Interest;
import vn.travelmate.domain.model.City;

public final class SqliteCatalog implements CatalogStore {
    private final DataSource source;

    public SqliteCatalog(DataSource source, List<Attraction> samples) throws SQLException {
        this.source = source;
        try (var connection = source.getConnection(); var statement = connection.createStatement()) {
            connection.setAutoCommit(false);
            statement.executeUpdate("""
                    CREATE TABLE IF NOT EXISTS cities (
                        id TEXT PRIMARY KEY NOT NULL, name TEXT NOT NULL, active INTEGER NOT NULL DEFAULT 1)
                    """);
            initializeInterests(connection);
            statement.executeUpdate("INSERT OR IGNORE INTO cities(id,name) VALUES('danang','Đà Nẵng')");
            try (var seed = connection.prepareStatement("""
                    INSERT OR IGNORE INTO attractions(id,city_id,name,interest_id,minutes,fee) VALUES(?,?,?,?,?,?)
                    """)) {
                for (var a : samples) {
                    seed.setString(1, a.id());
                    seed.setString(2, a.cityId());
                    seed.setString(3, a.name());
                    seed.setString(4, a.interest().id());
                    seed.setInt(5, a.visitMinutes());
                    seed.setInt(6, a.estimatedCostVnd());
                    seed.executeUpdate();
                }
            }
            connection.commit();
        }
    }

    private void initializeInterests(Connection connection) throws SQLException {
        try (var sql = connection.createStatement()) {
            sql.executeUpdate("""
                    CREATE TABLE IF NOT EXISTS interests (
                        id TEXT PRIMARY KEY NOT NULL, name TEXT NOT NULL UNIQUE)
                    """);
            try (var seed = connection.prepareStatement("INSERT OR IGNORE INTO interests(id,name) VALUES(?,?)")) {
                for (var item : InMemoryAttractionCatalog.INTERESTS) {
                    seed.setString(1, item.id());
                    seed.setString(2, item.name());
                    seed.executeUpdate();
                }
            }
            boolean legacy;
            try (var rows = sql.executeQuery("SELECT 1 FROM pragma_table_info('attractions') WHERE name='interest'")) {
                legacy = rows.next();
            }
            if (legacy) {
                sql.executeUpdate("ALTER TABLE attractions RENAME TO legacy_attractions");
                sql.executeUpdate("""
                        INSERT OR IGNORE INTO interests(id,name)
                        SELECT 'legacy-' || hex(trim(interest)), trim(interest) FROM legacy_attractions
                        """);
            }
            sql.executeUpdate("""
                    CREATE TABLE IF NOT EXISTS attractions (
                        id TEXT PRIMARY KEY NOT NULL, city_id TEXT NOT NULL REFERENCES cities(id),
                        name TEXT NOT NULL, interest_id TEXT NOT NULL REFERENCES interests(id),
                        minutes INTEGER NOT NULL CHECK(minutes > 0), fee INTEGER NOT NULL CHECK(fee >= 0),
                        active INTEGER NOT NULL DEFAULT 1)
                    """);
            if (legacy) {
                sql.executeUpdate("""
                        INSERT INTO attractions(id,city_id,name,interest_id,minutes,fee,active)
                        SELECT a.id,a.city_id,a.name,i.id,a.minutes,a.fee,a.active
                        FROM legacy_attractions a LEFT JOIN interests i ON i.name=trim(a.interest)
                        ORDER BY a.rowid
                        """);
                sql.executeUpdate("DROP TABLE legacy_attractions");
            }
        }
    }

    @Override
    public List<Interest> interests() {
        return query("SELECT id,name FROM interests ORDER BY rowid",
                row -> new Interest(row.getString(1), row.getString(2)));
    }

    @FunctionalInterface
    private interface Mapper<T> {
        T read(ResultSet row) throws SQLException;
    }

    private <T> List<T> query(String sql, Mapper<T> mapper) {
        try (var connection = source.getConnection(); var statement = connection.prepareStatement(sql);
             var rows = statement.executeQuery()) {
            var results = new ArrayList<T>();
            while (rows.next()) results.add(mapper.read(rows));
            return results;
        } catch (SQLException e) {
            throw new IllegalStateException("Cannot load catalog", e);
        }
    }

    private boolean update(String sql, Object... values) {
        try (var connection = source.getConnection(); var statement = connection.prepareStatement(sql)) {
            for (int i = 0; i < values.length; i++) statement.setObject(i + 1, values[i]);
            return statement.executeUpdate() == 1;
        } catch (SQLException e) {
            throw new IllegalStateException("Cannot save catalog", e);
        }
    }

    @Override
    public List<City> cities() {
        return query("SELECT id,name FROM cities WHERE active=1 ORDER BY rowid",
                row -> new City(row.getString(1), row.getString(2)));
    }

    @Override
    public List<Attraction> findAll() {
        return query("""
                SELECT a.id,a.name,i.id,a.minutes,a.fee,a.city_id,i.name FROM attractions a
                JOIN interests i ON i.id=a.interest_id
                JOIN cities c ON c.id=a.city_id WHERE a.active=1 AND c.active=1 ORDER BY a.rowid
                """, row -> new Attraction(row.getString(1), row.getString(2),
                new Interest(row.getString(3), row.getString(7)),
                row.getInt(4), row.getInt(5), row.getString(6)));
    }

    @Override
    public boolean saveCity(City city, boolean create) {
        return update(create ? "INSERT INTO cities(name,id) VALUES(?,?)"
                : "UPDATE cities SET name=? WHERE id=? AND active=1", city.name(), city.id());
    }

    @Override
    public boolean saveAttraction(Attraction a, boolean create) {
        return update(create ? """
                INSERT INTO attractions(name,interest_id,minutes,fee,city_id,id)
                SELECT ?,?,?,?,?,? WHERE EXISTS(SELECT 1 FROM cities WHERE id=? AND active=1)
                """ : """
                UPDATE attractions SET name=?,interest_id=?,minutes=?,fee=?,city_id=?
                WHERE id=? AND active=1 AND city_id IN (SELECT id FROM cities WHERE active=1)
                AND EXISTS(SELECT 1 FROM cities WHERE id=? AND active=1)
                """, a.name(), a.interest().id(), a.visitMinutes(), a.estimatedCostVnd(), a.cityId(), a.id(), a.cityId());
    }

    @Override
    public boolean deactivateCity(String id) {
        return update("UPDATE cities SET active=0 WHERE id=? AND active=1", id);
    }

    @Override
    public boolean deactivateAttraction(String id) {
        return update("UPDATE attractions SET active=0 WHERE id=? AND active=1", id);
    }
}
