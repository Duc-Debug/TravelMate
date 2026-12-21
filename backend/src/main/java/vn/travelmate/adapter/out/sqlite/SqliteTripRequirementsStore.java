package vn.travelmate.adapter.out.sqlite;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Optional;
import org.sqlite.SQLiteDataSource;
import vn.travelmate.application.port.out.TripPlanningCatalog;
import vn.travelmate.application.port.out.TripRequirementsStore;
import vn.travelmate.domain.model.SavedTripRequirements;
import vn.travelmate.domain.model.SavedTripRequirements.Summary;
import vn.travelmate.domain.model.TripPlanningOptions;
import vn.travelmate.domain.model.TripPlanningOptions.City;
import vn.travelmate.domain.model.TripPlanningOptions.Selection;
import vn.travelmate.domain.model.TripRequirements;
import vn.travelmate.domain.model.TripRequirements.Day;

public final class SqliteTripRequirementsStore implements TripPlanningCatalog, TripRequirementsStore {
    private final SQLiteDataSource dataSource;

    public SqliteTripRequirementsStore(SQLiteDataSource dataSource) throws SQLException {
        this.dataSource = dataSource;
        try (var connection = dataSource.getConnection(); var statement = connection.createStatement()) {
            connection.setAutoCommit(false);
            try {
                boolean hasActiveFlag;
                try (var columns = statement.executeQuery("SELECT 1 FROM pragma_table_info('cities') WHERE name = 'active'")) {
                    hasActiveFlag = columns.next();
                }
                if (!hasActiveFlag) {
                    statement.executeUpdate("ALTER TABLE cities ADD COLUMN active INTEGER NOT NULL DEFAULT 1");
                }
                statement.executeUpdate("""
                        CREATE TABLE IF NOT EXISTS trip_departure_points (
                            id TEXT PRIMARY KEY NOT NULL,
                            city_id TEXT NOT NULL REFERENCES cities(id),
                            name TEXT NOT NULL
                        )
                        """);
                statement.executeUpdate("""
                        CREATE TABLE IF NOT EXISTS trip_requirements (
                            id INTEGER PRIMARY KEY,
                            owner_email TEXT NOT NULL REFERENCES accounts(email),
                            city_id TEXT NOT NULL REFERENCES cities(id),
                            start_date TEXT NOT NULL,
                            end_date TEXT NOT NULL,
                            budget_vnd INTEGER NOT NULL CHECK (budget_vnd >= 0)
                        )
                        """);
                statement.executeUpdate("""
                        CREATE TABLE IF NOT EXISTS trip_requirement_days (
                            trip_id INTEGER NOT NULL REFERENCES trip_requirements(id),
                            trip_date TEXT NOT NULL,
                            departure_point_id TEXT NOT NULL REFERENCES trip_departure_points(id),
                            start_time TEXT NOT NULL,
                            end_time TEXT NOT NULL,
                            PRIMARY KEY (trip_id, trip_date)
                        )
                        """);
                statement.executeUpdate("""
                        CREATE TABLE IF NOT EXISTS trip_requirement_interests (
                            trip_id INTEGER NOT NULL REFERENCES trip_requirements(id),
                            interest_id TEXT NOT NULL,
                            weight INTEGER NOT NULL CHECK (weight BETWEEN 1 AND 5),
                            PRIMARY KEY (trip_id, interest_id)
                        )
                        """);
                statement.executeUpdate("""
                        CREATE INDEX IF NOT EXISTS trip_requirements_owner_idx
                        ON trip_requirements (owner_email, id)
                        """);
                statement.executeUpdate("""
                        INSERT INTO cities (id, name) VALUES ('hue', 'Huế') ON CONFLICT(id) DO NOTHING
                        """);
                statement.executeUpdate("""
                        INSERT INTO trip_departure_points (id, city_id, name) VALUES
                            ('hue-station', 'hue', 'Ga Huế'),
                            ('hue-south-terminal', 'hue', 'Bến xe phía Nam'),
                            ('da-nang-station', 'danang', 'Ga Đà Nẵng'),
                            ('da-nang-airport', 'danang', 'Sân bay Đà Nẵng')
                        ON CONFLICT(id) DO NOTHING
                        """);
                SqliteScheduleDataStore.initializeStartPoints(connection);
                statement.executeUpdate("""
                        INSERT OR IGNORE INTO start_points(id,city_id,name)
                        SELECT id,city_id,name FROM trip_departure_points
                        """);
                connection.commit();
            } catch (SQLException exception) {
                connection.rollback();
                throw exception;
            }
        }
    }

    @Override
    public TripPlanningOptions options() {
        try (var connection = dataSource.getConnection();
             var statement = connection.prepareStatement("""
                     SELECT c.id, c.name, p.id, p.name FROM cities c
                     LEFT JOIN start_points p ON p.city_id = c.id AND p.active = 1
                     WHERE c.active = 1 ORDER BY c.id, p.id
                     """);
             var rows = statement.executeQuery()) {
            var names = new LinkedHashMap<String, String>();
            var points = new LinkedHashMap<String, List<Selection>>();
            while (rows.next()) {
                String cityId = rows.getString(1);
                names.putIfAbsent(cityId, rows.getString(2));
                var cityPoints = points.computeIfAbsent(cityId, id -> new ArrayList<>());
                String pointId = rows.getString(3);
                if (pointId != null) {
                    cityPoints.add(new Selection(pointId, rows.getString(4)));
                }
            }
            return new TripPlanningOptions(names.entrySet().stream()
                    .map(entry -> new City(entry.getKey(), entry.getValue(), points.get(entry.getKey()))).toList(),
                    interests(connection));
        } catch (SQLException exception) {
            throw new IllegalStateException("Trip planning catalog unavailable", exception);
        }
    }

    private static List<Selection> interests(Connection connection) throws SQLException {
        try (var statement = connection.prepareStatement("SELECT id,name FROM interests ORDER BY rowid");
             var rows = statement.executeQuery()) {
            var interests = new ArrayList<Selection>();
            while (rows.next()) {
                interests.add(new Selection(rows.getString(1), rows.getString(2)));
            }
            return List.copyOf(interests);
        }
    }

    @Override
    public Optional<Long> create(String ownerEmail, TripRequirements requirements) {
        try (var connection = dataSource.getConnection()) {
            connection.setAutoCommit(false);
            try (var trip = connection.prepareStatement("""
                    INSERT INTO trip_requirements (owner_email, city_id, start_date, end_date, budget_vnd)
                    SELECT ?, id, ?, ?, ? FROM cities WHERE id = ? AND active = 1
                    RETURNING id
                    """)) {
                trip.setString(1, ownerEmail);
                trip.setString(2, requirements.startDate().toString());
                trip.setString(3, requirements.endDate().toString());
                trip.setLong(4, requirements.budgetVnd());
                trip.setString(5, requirements.cityId());
                long id;
                try (var result = trip.executeQuery()) {
                    if (!result.next()) {
                        return Optional.empty();
                    }
                    id = result.getLong(1);
                }
                saveDeparturePoints(connection, requirements);
                saveDetails(connection, id, requirements);
                connection.commit();
                return Optional.of(id);
            } catch (SQLException exception) {
                connection.rollback();
                throw exception;
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("Cannot save trip requirements", exception);
        }
    }

    private static void saveDeparturePoints(Connection connection, TripRequirements requirements) throws SQLException {
        try (var statement = connection.prepareStatement("""
                INSERT INTO trip_departure_points(id,city_id,name)
                SELECT id,city_id,name FROM start_points WHERE id=? AND city_id=? AND active=1
                ON CONFLICT(id) DO UPDATE SET name=excluded.name
                """)) {
            for (Day day : requirements.days()) {
                statement.setString(1, day.departurePointId());
                statement.setString(2, requirements.cityId());
                if (statement.executeUpdate() != 1) {
                    throw new SQLException("Departure point is no longer available");
                }
            }
        }
    }

    private static void saveDetails(Connection connection, long id, TripRequirements requirements) throws SQLException {
        try (var days = connection.prepareStatement("""
                     INSERT INTO trip_requirement_days
                         (trip_id, trip_date, departure_point_id, start_time, end_time)
                     VALUES (?, ?, ?, ?, ?)
                     """);
             var interests = connection.prepareStatement("""
                     INSERT INTO trip_requirement_interests (trip_id, interest_id, weight) VALUES (?, ?, ?)
                     """)) {
            for (Day day : requirements.days()) {
                days.setLong(1, id);
                days.setString(2, day.date().toString());
                days.setString(3, day.departurePointId());
                days.setString(4, day.startTime().toString());
                days.setString(5, day.endTime().toString());
                days.addBatch();
            }
            days.executeBatch();
            for (var interest : requirements.interests().entrySet()) {
                interests.setLong(1, id);
                interests.setString(2, interest.getKey());
                interests.setInt(3, interest.getValue());
                interests.addBatch();
            }
            interests.executeBatch();
        }
    }

    @Override
    public List<Summary> findAllOwnedBy(String ownerEmail) {
        try (var connection = dataSource.getConnection();
             var statement = connection.prepareStatement("""
                     SELECT t.id, c.name, t.start_date, t.end_date, t.budget_vnd
                     FROM trip_requirements t JOIN cities c ON c.id = t.city_id
                     WHERE t.owner_email = ? ORDER BY t.id DESC
                     """)) {
            statement.setString(1, ownerEmail);
            try (var rows = statement.executeQuery()) {
                var trips = new ArrayList<Summary>();
                while (rows.next()) {
                    trips.add(new Summary(rows.getLong(1), rows.getString(2), LocalDate.parse(rows.getString(3)),
                            LocalDate.parse(rows.getString(4)), rows.getLong(5)));
                }
                return List.copyOf(trips);
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("Cannot list trip requirements", exception);
        }
    }

    @Override
    public Optional<SavedTripRequirements> findOwnedBy(String ownerEmail, long id) {
        try (var connection = dataSource.getConnection();
             var statement = connection.prepareStatement("""
                     SELECT t.city_id, c.name, t.start_date, t.end_date, t.budget_vnd
                     FROM trip_requirements t JOIN cities c ON c.id = t.city_id
                     WHERE t.owner_email = ? AND t.id = ?
                     """)) {
            statement.setString(1, ownerEmail);
            statement.setLong(2, id);
            try (var row = statement.executeQuery()) {
                return row.next() ? Optional.of(readDetails(connection, id, row)) : Optional.empty();
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("Cannot load trip requirements", exception);
        }
    }

    private static SavedTripRequirements readDetails(Connection connection, long id, ResultSet trip) throws SQLException {
        var days = new ArrayList<Day>();
        var pointNames = new LinkedHashMap<String, String>();
        var interests = new LinkedHashMap<String, Integer>();
        try (var statement = connection.prepareStatement("""
                SELECT d.trip_date, d.departure_point_id, d.start_time, d.end_time, p.name
                FROM trip_requirement_days d JOIN trip_departure_points p ON p.id = d.departure_point_id
                WHERE d.trip_id = ? ORDER BY d.trip_date
                """)) {
            statement.setLong(1, id);
            try (var rows = statement.executeQuery()) {
                while (rows.next()) {
                    String point = rows.getString(2);
                    days.add(new Day(LocalDate.parse(rows.getString(1)), point,
                            LocalTime.parse(rows.getString(3)), LocalTime.parse(rows.getString(4))));
                    pointNames.put(point, rows.getString(5));
                }
            }
        }
        try (var statement = connection.prepareStatement("""
                SELECT interest_id, weight FROM trip_requirement_interests WHERE trip_id = ? ORDER BY interest_id
                """)) {
            statement.setLong(1, id);
            try (var rows = statement.executeQuery()) {
                while (rows.next()) {
                    interests.put(rows.getString(1), rows.getInt(2));
                }
            }
        }
        var requirements = new TripRequirements(trip.getString(1), LocalDate.parse(trip.getString(3)),
                LocalDate.parse(trip.getString(4)), days, interests, trip.getLong(5));
        return new SavedTripRequirements(id, trip.getString(2), requirements, pointNames);
    }
}
