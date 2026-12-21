package vn.travelmate.adapter.out.sqlite;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import javax.sql.DataSource;
import vn.travelmate.application.port.out.CatalogStore;
import vn.travelmate.domain.model.Attraction;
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
            statement.executeUpdate("""
                    CREATE TABLE IF NOT EXISTS attractions (
                        id TEXT PRIMARY KEY NOT NULL, city_id TEXT NOT NULL REFERENCES cities(id),
                        name TEXT NOT NULL, interest TEXT NOT NULL, minutes INTEGER NOT NULL CHECK(minutes > 0),
                        fee INTEGER NOT NULL CHECK(fee >= 0), active INTEGER NOT NULL DEFAULT 1)
                    """);
            statement.executeUpdate("INSERT OR IGNORE INTO cities(id,name) VALUES('danang','Đà Nẵng')");
            try (var seed = connection.prepareStatement("""
                    INSERT OR IGNORE INTO attractions(id,city_id,name,interest,minutes,fee) VALUES(?,?,?,?,?,?)
                    """)) {
                for (var a : samples) {
                    seed.setString(1, a.id());
                    seed.setString(2, a.cityId());
                    seed.setString(3, a.name());
                    seed.setString(4, a.interest());
                    seed.setInt(5, a.visitMinutes());
                    seed.setInt(6, a.estimatedCostVnd());
                    seed.executeUpdate();
                }
            }
            connection.commit();
        }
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
                SELECT a.id,a.name,a.interest,a.minutes,a.fee,a.city_id FROM attractions a
                JOIN cities c ON c.id=a.city_id WHERE a.active=1 AND c.active=1 ORDER BY a.rowid
                """, row -> new Attraction(row.getString(1), row.getString(2), row.getString(3),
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
                INSERT INTO attractions(name,interest,minutes,fee,city_id,id)
                SELECT ?,?,?,?,?,? WHERE EXISTS(SELECT 1 FROM cities WHERE id=? AND active=1)
                """ : """
                UPDATE attractions SET name=?,interest=?,minutes=?,fee=?,city_id=?
                WHERE id=? AND active=1 AND city_id IN (SELECT id FROM cities WHERE active=1)
                AND EXISTS(SELECT 1 FROM cities WHERE id=? AND active=1)
                """, a.name(), a.interest(), a.visitMinutes(), a.estimatedCostVnd(), a.cityId(), a.id(), a.cityId());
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
