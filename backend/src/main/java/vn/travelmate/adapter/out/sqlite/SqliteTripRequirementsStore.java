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
import tools.jackson.databind.json.JsonMapper;
import vn.travelmate.application.port.out.TripPlanningCatalog;
import vn.travelmate.application.port.out.TripRequirementsStore;
import vn.travelmate.domain.model.SavedTripRequirements;
import vn.travelmate.domain.model.ItineraryCheck.PlanDay;
import vn.travelmate.domain.model.SavedItinerary.Rules;
import vn.travelmate.domain.model.SavedTripRequirements.Summary;
import vn.travelmate.domain.model.TripPlanningOptions;
import vn.travelmate.domain.model.TripPlanningOptions.City;
import vn.travelmate.domain.model.TripPlanningOptions.Selection;
import vn.travelmate.domain.model.TripRequirements;
import vn.travelmate.domain.model.TripRequirements.Day;

public final class SqliteTripRequirementsStore implements TripPlanningCatalog, TripRequirementsStore {
    private static final JsonMapper JSON = JsonMapper.builder().build();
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
                        CREATE TABLE IF NOT EXISTS requirement_itineraries (
                            requirement_id INTEGER PRIMARY KEY REFERENCES trip_requirements(id) ON DELETE CASCADE,
                            trip_id INTEGER NOT NULL UNIQUE REFERENCES saved_trip_itineraries(trip_id) ON DELETE CASCADE
                        )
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
                if (hasScheduleStartPoints(connection)) {
                    statement.executeUpdate("""
                            INSERT OR IGNORE INTO start_points (id, city_id, name)
                            SELECT id, city_id, name FROM trip_departure_points
                            """);
                }
                connection.commit();
            } catch (SQLException exception) {
                connection.rollback();
                throw exception;
            }
        }
    }

    @Override
    public TripPlanningOptions options() {
        try (var connection = dataSource.getConnection()) {
            var names = new LinkedHashMap<String, String>();
            var points = new LinkedHashMap<String, List<Selection>>();
            String availablePoints = hasScheduleStartPoints(connection)
                    ? """
                      (SELECT id, city_id, name FROM start_points WHERE active = 1
                       UNION ALL SELECT p.id, p.city_id, p.name FROM trip_departure_points p
                       WHERE NOT EXISTS (SELECT 1 FROM start_points s WHERE s.id = p.id))
                      """
                    : "trip_departure_points";
            try (var statement = connection.createStatement();
                 var rows = statement.executeQuery("""
                         SELECT c.id, c.name, p.id, p.name FROM cities c
                         LEFT JOIN %s p ON p.city_id = c.id
                         WHERE c.active = 1 ORDER BY c.id, p.id
                         """.formatted(availablePoints))) {
                while (rows.next()) {
                    String cityId = rows.getString(1);
                    names.putIfAbsent(cityId, rows.getString(2));
                    var cityPoints = points.computeIfAbsent(cityId, id -> new ArrayList<>());
                    String pointId = rows.getString(3);
                    if (pointId != null) cityPoints.add(new Selection(pointId, rows.getString(4)));
                }
            }
            return new TripPlanningOptions(names.entrySet().stream()
                    .map(entry -> new City(entry.getKey(), entry.getValue(), points.get(entry.getKey()))).toList(),
                    interests(connection));
        } catch (SQLException exception) {
            throw new IllegalStateException("Trip planning catalog unavailable", exception);
        }
    }

    private static boolean hasScheduleStartPoints(Connection connection) throws SQLException {
        try (var statement = connection.createStatement();
             var rows = statement.executeQuery("SELECT 1 FROM sqlite_master WHERE type = 'table' AND name = 'start_points'")) {
            return rows.next();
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
        return create(ownerEmail, requirements, null);
    }

    @Override
    public Optional<Long> create(String ownerEmail, TripRequirements requirements, Rules rules) {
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
                saveDetails(connection, id, requirements);
                if (rules != null) createDraft(connection, id, ownerEmail, requirements, rules);
                connection.commit();
                return Optional.of(id);
            } catch (SQLException | RuntimeException exception) {
                connection.rollback();
                throw exception;
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("Cannot save trip requirements", exception);
        }
    }

    @Override
    public boolean update(String ownerEmail, SavedTripRequirements current, TripRequirements requirements,
                          Rules rules, List<PlanDay> plan, String summary) {
        try (var connection = dataSource.getConnection()) {
            connection.setAutoCommit(false);
            try (var trip = connection.prepareStatement("""
                    UPDATE trip_requirements SET start_date = ?, end_date = ?, budget_vnd = ?
                    WHERE id = ? AND owner_email = ?
                      AND (SELECT i.revision FROM requirement_itineraries r
                           JOIN saved_trip_itineraries i ON i.trip_id = r.trip_id
                           WHERE r.requirement_id = trip_requirements.id) IS ?
                      AND EXISTS (SELECT 1 FROM cities WHERE id = trip_requirements.city_id AND active = 1)
                    """)) {
                trip.setString(1, requirements.startDate().toString());
                trip.setString(2, requirements.endDate().toString());
                trip.setLong(3, requirements.budgetVnd());
                trip.setLong(4, current.id());
                trip.setString(5, ownerEmail);
                trip.setObject(6, current.itineraryRevision());
                if (trip.executeUpdate() == 0) {
                    connection.rollback();
                    return false;
                }
                try (var days = connection.prepareStatement("DELETE FROM trip_requirement_days WHERE trip_id = ?");
                     var interests = connection.prepareStatement("DELETE FROM trip_requirement_interests WHERE trip_id = ?")) {
                    days.setLong(1, current.id());
                    days.executeUpdate();
                    interests.setLong(1, current.id());
                    interests.executeUpdate();
                }
                saveDetails(connection, current.id(), requirements);
                if (current.itineraryId() == null) {
                    createDraft(connection, current.id(), ownerEmail, requirements, rules);
                } else {
                    updateDraft(connection, current.itineraryId(), requirements, rules, plan, summary);
                }
                connection.commit();
                return true;
            } catch (SQLException | RuntimeException error) {
                connection.rollback();
                throw error;
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("Cannot update trip requirements", exception);
        }
    }

    private static void createDraft(Connection connection, long requirementId, String owner, TripRequirements requirements,
                                    Rules rules) throws SQLException {
        long tripId;
        try (var statement = connection.prepareStatement("""
                INSERT INTO saved_trips (owner_email, title, trip_date, itinerary)
                SELECT ?, name, ?, 'Chưa có lượt tham quan' FROM cities WHERE id = ?
                RETURNING id
                """)) {
            statement.setString(1, owner);
            statement.setString(2, requirements.startDate().toString());
            statement.setString(3, requirements.cityId());
            try (var result = statement.executeQuery()) {
                if (!result.next()) throw new SQLException("Missing itinerary city");
                tripId = result.getLong(1);
            }
        }
        try (var draft = connection.prepareStatement("""
                INSERT INTO saved_trip_itineraries (trip_id, rules_json, plan_json) VALUES (?, ?, '[]')
                """);
             var link = connection.prepareStatement("""
                INSERT INTO requirement_itineraries (requirement_id, trip_id) VALUES (?, ?)
                """)) {
            draft.setLong(1, tripId);
            draft.setString(2, JSON.writeValueAsString(rules));
            draft.executeUpdate();
            link.setLong(1, requirementId);
            link.setLong(2, tripId);
            link.executeUpdate();
        }
    }

    private static void updateDraft(Connection connection, long tripId, TripRequirements requirements,
                                    Rules rules, List<PlanDay> plan, String summary) throws SQLException {
        try (var draft = connection.prepareStatement("""
                UPDATE saved_trip_itineraries SET rules_json = ?, plan_json = ?, summary = ?,
                    status = 'DRAFT', revision = revision + 1 WHERE trip_id = ?
                """);
             var trip = connection.prepareStatement("UPDATE saved_trips SET trip_date = ? WHERE id = ?")) {
            draft.setString(1, JSON.writeValueAsString(rules));
            draft.setString(2, JSON.writeValueAsString(plan));
            draft.setString(3, summary);
            draft.setLong(4, tripId);
            if (draft.executeUpdate() != 1) throw new SQLException("Missing linked itinerary");
            trip.setString(1, requirements.startDate().toString());
            trip.setLong(2, tripId);
            trip.executeUpdate();
        }
    }

    private static void saveDetails(Connection connection, long id, TripRequirements requirements) throws SQLException {
        if (hasScheduleStartPoints(connection)) {
            try (var points = connection.prepareStatement("""
                    INSERT OR IGNORE INTO trip_departure_points (id, city_id, name)
                    SELECT id, city_id, name FROM start_points WHERE id = ? AND city_id = ? AND active = 1
                    """)) {
                for (String point : requirements.days().stream().map(Day::departurePointId).distinct().toList()) {
                    points.setString(1, point);
                    points.setString(2, requirements.cityId());
                    points.addBatch();
                }
                points.executeBatch();
            }
        }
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
        return findDetails(ownerEmail, id, null);
    }

    @Override
    public Optional<SavedTripRequirements> findByItinerary(String ownerEmail, long itineraryId) {
        return findDetails(ownerEmail, null, itineraryId);
    }

    private Optional<SavedTripRequirements> findDetails(String ownerEmail, Long requirementId, Long itineraryId) {
        try (var connection = dataSource.getConnection()) {
            connection.setAutoCommit(false);
            return findDetails(connection, ownerEmail, requirementId, itineraryId);
        } catch (SQLException exception) {
            throw new IllegalStateException("Cannot load trip requirements", exception);
        }
    }

    private static Optional<SavedTripRequirements> findDetails(Connection connection, String ownerEmail,
                                                               Long requirementId, Long itineraryId) throws SQLException {
        try (
             var statement = connection.prepareStatement("""
                     SELECT t.city_id, c.name, t.start_date, t.end_date, t.budget_vnd, i.trip_id, i.revision, t.id
                     FROM trip_requirements t JOIN cities c ON c.id = t.city_id
                     LEFT JOIN requirement_itineraries r ON r.requirement_id = t.id
                     LEFT JOIN saved_trip_itineraries i ON i.trip_id = r.trip_id
                     WHERE t.owner_email = ? AND (t.id = ? OR r.trip_id = ?)
                     """)) {
            statement.setString(1, ownerEmail);
            statement.setObject(2, requirementId);
            statement.setObject(3, itineraryId);
            try (var row = statement.executeQuery()) {
                return row.next() ? Optional.of(readDetails(connection, row.getLong(8), row)) : Optional.empty();
            }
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
        long draftId = trip.getLong(6);
        return trip.wasNull() ? new SavedTripRequirements(id, trip.getString(2), requirements, pointNames, null, null)
                : new SavedTripRequirements(id, trip.getString(2), requirements, pointNames, draftId, trip.getLong(7));
    }
}
