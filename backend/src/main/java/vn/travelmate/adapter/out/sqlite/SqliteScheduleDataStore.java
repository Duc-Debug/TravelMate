package vn.travelmate.adapter.out.sqlite;

import java.sql.SQLException;
import java.sql.Connection;
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.sql.DataSource;
import vn.travelmate.application.port.out.ScheduleDataStore;
import vn.travelmate.domain.model.DayOpeningSchedule;
import vn.travelmate.domain.model.OpeningWindow;
import vn.travelmate.domain.model.StartPoint;
import vn.travelmate.domain.model.TravelLeg;
import vn.travelmate.domain.model.TravelLeg.FromKind;

public final class SqliteScheduleDataStore implements ScheduleDataStore {
    private final DataSource source;

    public SqliteScheduleDataStore(DataSource source) throws SQLException {
        this.source = source;
        try (var connection = source.getConnection(); var statement = connection.createStatement()) {
            connection.setAutoCommit(false);
            statement.executeUpdate("""
                    CREATE TABLE IF NOT EXISTS attraction_opening_hours (
                        attraction_id TEXT NOT NULL REFERENCES attractions(id),
                        day_of_week TEXT NOT NULL,
                        slot_index INTEGER NOT NULL,
                        open_time TEXT NOT NULL,
                        close_time TEXT NOT NULL,
                        PRIMARY KEY (attraction_id, day_of_week, slot_index)
                    )
                    """);
            statement.executeUpdate("""
                    CREATE TABLE IF NOT EXISTS attraction_closed_days (
                        attraction_id TEXT NOT NULL REFERENCES attractions(id),
                        day_of_week TEXT NOT NULL,
                        PRIMARY KEY (attraction_id, day_of_week)
                    )
                    """);
            initializeStartPoints(connection);
            boolean legacyLegs;
            try (var rows = statement.executeQuery("SELECT 1 FROM pragma_table_info('travel_legs') WHERE name='from_attraction_id'")) {
                legacyLegs = rows.next();
            }
            if (legacyLegs) statement.executeUpdate("ALTER TABLE travel_legs RENAME TO legacy_travel_legs");
            statement.executeUpdate("""
                    CREATE TABLE IF NOT EXISTS travel_legs (
                        city_id TEXT NOT NULL REFERENCES cities(id),
                        from_kind TEXT NOT NULL CHECK (from_kind IN ('START_POINT', 'ATTRACTION')),
                        from_id TEXT NOT NULL,
                        to_attraction_id TEXT NOT NULL REFERENCES attractions(id),
                        minutes INTEGER NOT NULL CHECK (minutes >= 0),
                        PRIMARY KEY (city_id, from_kind, from_id, to_attraction_id)
                    )
                    """);
            if (legacyLegs) {
                statement.executeUpdate("""
                        INSERT INTO travel_legs(city_id,from_kind,from_id,to_attraction_id,minutes)
                        SELECT a.city_id,'ATTRACTION',l.from_attraction_id,l.to_attraction_id,l.travel_minutes
                        FROM legacy_travel_legs l JOIN attractions a ON a.id=l.from_attraction_id
                        """);
                statement.executeUpdate("DROP TABLE legacy_travel_legs");
            }
            statement.executeUpdate("""
                    INSERT OR IGNORE INTO start_points (id, city_id, name)
                    SELECT 'da-nang-station', 'danang', 'Ga Đà Nẵng'
                    WHERE EXISTS (SELECT 1 FROM cities WHERE id = 'danang')
                    """);
            connection.commit();
        }
    }

    static void initializeStartPoints(Connection connection) throws SQLException {
        try (var statement = connection.createStatement()) {
            statement.executeUpdate("""
                    CREATE TABLE IF NOT EXISTS start_points (
                        id TEXT PRIMARY KEY NOT NULL,
                        city_id TEXT NOT NULL REFERENCES cities(id),
                        name TEXT NOT NULL,
                        active INTEGER NOT NULL DEFAULT 1
                    )
                    """);
        }
    }

    @Override
    public boolean hasActiveAttraction(String attractionId) {
        try (var connection = source.getConnection();
             var statement = connection.prepareStatement("""
                     SELECT 1 FROM attractions a
                     JOIN cities c ON c.id = a.city_id
                     WHERE a.id = ? AND a.active = 1 AND c.active = 1
                     """)) {
            statement.setString(1, attractionId);
            try (var rows = statement.executeQuery()) {
                return rows.next();
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Cannot verify attraction", e);
        }
    }

    @Override
    public boolean hasActiveCity(String cityId) {
        try (var connection = source.getConnection();
             var statement = connection.prepareStatement("SELECT 1 FROM cities WHERE id = ? AND active = 1")) {
            statement.setString(1, cityId);
            try (var rows = statement.executeQuery()) {
                return rows.next();
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Cannot verify city", e);
        }
    }

    @Override
    public List<DayOpeningSchedule> openingHours(String attractionId) {
        Set<DayOfWeek> closedDays = new HashSet<>();
        Map<DayOfWeek, List<OpeningWindow>> windowsByDay = new EnumMap<>(DayOfWeek.class);
        try (var connection = source.getConnection()) {
            try (var closedStmt = connection.prepareStatement(
                    "SELECT day_of_week FROM attraction_closed_days WHERE attraction_id = ?")) {
                closedStmt.setString(1, attractionId);
                try (var rows = closedStmt.executeQuery()) {
                    while (rows.next()) {
                        closedDays.add(DayOfWeek.valueOf(rows.getString(1)));
                    }
                }
            }
            try (var hoursStmt = connection.prepareStatement("""
                    SELECT day_of_week, open_time, close_time FROM attraction_opening_hours
                    WHERE attraction_id = ? ORDER BY day_of_week, slot_index
                    """)) {
                hoursStmt.setString(1, attractionId);
                try (var rows = hoursStmt.executeQuery()) {
                    while (rows.next()) {
                        var day = DayOfWeek.valueOf(rows.getString(1));
                        var window = new OpeningWindow(LocalTime.parse(rows.getString(2)),
                                LocalTime.parse(rows.getString(3)));
                        windowsByDay.computeIfAbsent(day, ignored -> new ArrayList<>()).add(window);
                    }
                }
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Cannot load opening hours", e);
        }
        List<DayOpeningSchedule> result = new ArrayList<>();
        for (DayOfWeek day : DayOfWeek.values()) {
            boolean closed = closedDays.contains(day);
            List<OpeningWindow> windows = closed ? List.of() : windowsByDay.getOrDefault(day, List.of());
            result.add(new DayOpeningSchedule(day, closed, windows));
        }
        return List.copyOf(result);
    }

    @Override
    public void saveOpeningHours(String attractionId, List<DayOpeningSchedule> schedules) {
        try (var connection = source.getConnection()) {
            connection.setAutoCommit(false);
            try {
                try (var deleteHours = connection.prepareStatement(
                        "DELETE FROM attraction_opening_hours WHERE attraction_id = ?")) {
                    deleteHours.setString(1, attractionId);
                    deleteHours.executeUpdate();
                }
                try (var deleteClosed = connection.prepareStatement(
                        "DELETE FROM attraction_closed_days WHERE attraction_id = ?")) {
                    deleteClosed.setString(1, attractionId);
                    deleteClosed.executeUpdate();
                }
                try (var insertClosed = connection.prepareStatement(
                        "INSERT INTO attraction_closed_days (attraction_id, day_of_week) VALUES (?, ?)");
                     var insertHours = connection.prepareStatement("""
                             INSERT INTO attraction_opening_hours
                             (attraction_id, day_of_week, slot_index, open_time, close_time)
                             VALUES (?, ?, ?, ?, ?)
                             """)) {
                    for (var schedule : schedules) {
                        if (schedule.closed()) {
                            insertClosed.setString(1, attractionId);
                            insertClosed.setString(2, schedule.dayOfWeek().name());
                            insertClosed.executeUpdate();
                        } else {
                            var windows = schedule.windows();
                            for (int i = 0; i < windows.size(); i++) {
                                var window = windows.get(i);
                                insertHours.setString(1, attractionId);
                                insertHours.setString(2, schedule.dayOfWeek().name());
                                insertHours.setInt(3, i);
                                insertHours.setString(4, window.openTime().toString());
                                insertHours.setString(5, window.closeTime().toString());
                                insertHours.executeUpdate();
                            }
                        }
                    }
                }
                connection.commit();
            } catch (SQLException e) {
                connection.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Cannot save opening hours", e);
        }
    }

    @Override
    public List<StartPoint> startPoints(String cityId) {
        try (var connection = source.getConnection();
             var statement = connection.prepareStatement("""
                     SELECT id, city_id, name FROM start_points
                     WHERE city_id = ? AND active = 1 ORDER BY rowid
                     """)) {
            statement.setString(1, cityId);
            try (var rows = statement.executeQuery()) {
                var results = new ArrayList<StartPoint>();
                while (rows.next()) {
                    results.add(new StartPoint(rows.getString(1), rows.getString(2), rows.getString(3)));
                }
                return List.copyOf(results);
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Cannot load start points", e);
        }
    }

    @Override
    public boolean saveStartPoint(StartPoint startPoint, boolean create) {
        try (var connection = source.getConnection();
             var statement = connection.prepareStatement(create ? """
                     INSERT INTO start_points (name, city_id, id)
                     SELECT ?, ?, ? WHERE EXISTS (SELECT 1 FROM cities WHERE id = ? AND active = 1)
                     """ : """
                     UPDATE start_points SET name = ?
                     WHERE id = ? AND city_id = ? AND active = 1
                     """)) {
            if (create) {
                statement.setString(1, startPoint.name());
                statement.setString(2, startPoint.cityId());
                statement.setString(3, startPoint.id());
                statement.setString(4, startPoint.cityId());
            } else {
                statement.setString(1, startPoint.name());
                statement.setString(2, startPoint.id());
                statement.setString(3, startPoint.cityId());
            }
            return statement.executeUpdate() == 1;
        } catch (SQLException e) {
            throw new IllegalStateException("Cannot save start point", e);
        }
    }

    @Override
    public List<TravelLeg> travelLegs(String cityId) {
        try (var connection = source.getConnection();
             var statement = connection.prepareStatement("""
                     SELECT city_id, from_kind, from_id, to_attraction_id, minutes
                     FROM travel_legs WHERE city_id = ? ORDER BY rowid
                     """)) {
            statement.setString(1, cityId);
            try (var rows = statement.executeQuery()) {
                var results = new ArrayList<TravelLeg>();
                while (rows.next()) {
                    results.add(new TravelLeg(rows.getString(1), FromKind.valueOf(rows.getString(2)),
                            rows.getString(3), rows.getString(4), rows.getInt(5)));
                }
                return List.copyOf(results);
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Cannot load travel legs", e);
        }
    }

    @Override
    public void saveTravelLegs(String cityId, List<TravelLeg> legs) {
        try (var connection = source.getConnection()) {
            connection.setAutoCommit(false);
            try {
                try (var delete = connection.prepareStatement("DELETE FROM travel_legs WHERE city_id = ?")) {
                    delete.setString(1, cityId);
                    delete.executeUpdate();
                }
                try (var insert = connection.prepareStatement("""
                        INSERT INTO travel_legs (city_id, from_kind, from_id, to_attraction_id, minutes)
                        VALUES (?, ?, ?, ?, ?)
                        """)) {
                    for (var leg : legs) {
                        insert.setString(1, cityId);
                        insert.setString(2, leg.fromKind().name());
                        insert.setString(3, leg.fromId());
                        insert.setString(4, leg.toAttractionId());
                        insert.setInt(5, leg.minutes());
                        insert.executeUpdate();
                    }
                }
                connection.commit();
            } catch (SQLException e) {
                connection.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Cannot save travel legs", e);
        }
    }
}
