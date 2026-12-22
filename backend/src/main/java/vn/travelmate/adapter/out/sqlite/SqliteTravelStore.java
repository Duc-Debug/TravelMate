package vn.travelmate.adapter.out.sqlite;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.sqlite.SQLiteDataSource;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;
import vn.travelmate.application.port.out.AccountAuthenticator;
import vn.travelmate.application.port.out.SavedTripStore;
import vn.travelmate.application.port.out.TravelerAccountRegistration;
import vn.travelmate.domain.model.AccountIdentity;
import vn.travelmate.domain.model.AccountIdentity.Role;
import vn.travelmate.domain.model.ItineraryCheck.PlanDay;
import vn.travelmate.domain.model.SavedItinerary;
import vn.travelmate.domain.model.SavedTrip;

public final class SqliteTravelStore implements AccountAuthenticator, SavedTripStore, TravelerAccountRegistration {
    private static final JsonMapper JSON = JsonMapper.builder().build();
    private static final TypeReference<List<PlanDay>> PLAN_TYPE = new TypeReference<>() {};
    private final SQLiteDataSource dataSource;
    private final String missingAccountHash = PasswordHash.encode("");

    public SqliteTravelStore(SQLiteDataSource dataSource) throws SQLException {
        this.dataSource = dataSource;
        try (var connection = dataSource.getConnection(); var statement = connection.createStatement()) {
            connection.setAutoCommit(false);
            statement.executeUpdate("""
                    CREATE TABLE IF NOT EXISTS accounts (
                        email TEXT PRIMARY KEY NOT NULL,
                        role TEXT NOT NULL CHECK (role IN ('TRAVELER', 'ADMINISTRATOR')),
                        password_hash TEXT NOT NULL
                    )
                    """);
            statement.executeUpdate("""
                    CREATE TABLE IF NOT EXISTS saved_trips (
                        id INTEGER PRIMARY KEY,
                        owner_email TEXT NOT NULL REFERENCES accounts(email),
                        title TEXT NOT NULL,
                        trip_date TEXT NOT NULL,
                        itinerary TEXT NOT NULL
                    )
                    """);
            statement.executeUpdate("""
                    CREATE TABLE IF NOT EXISTS saved_trip_itineraries (
                        trip_id INTEGER PRIMARY KEY REFERENCES saved_trips(id) ON DELETE CASCADE,
                        revision INTEGER NOT NULL DEFAULT 0,
                        status TEXT NOT NULL DEFAULT 'DRAFT',
                        rules_json TEXT NOT NULL,
                        plan_json TEXT NOT NULL,
                        summary TEXT
                    )
                    """);
            ensureItineraryStatusColumn(statement);
            createDemoItineraryIfPresent(connection);
            connection.commit();
        }
    }

    public void seedDemo(String travelerPassword, String administratorPassword) throws SQLException {
        if (travelerPassword.isBlank() || administratorPassword.isBlank()
                || travelerPassword.length() > 256 || administratorPassword.length() > 256
                || travelerPassword.equals(administratorPassword)) {
            throw new IllegalArgumentException("Demo mode requires two different nonblank passwords of at most 256 characters");
        }
        try (var connection = dataSource.getConnection()) {
            connection.setAutoCommit(false);
            insertAccount(connection, "traveler@example.test", Role.TRAVELER, travelerPassword);
            insertAccount(connection, "admin@example.test", Role.ADMINISTRATOR, administratorPassword);
            try (var statement = connection.prepareStatement("""
                    INSERT INTO saved_trips (id, owner_email, title, trip_date, itinerary)
                    VALUES (1, 'traveler@example.test', 'Một ngày ở Đà Nẵng', ?, ?)
                    ON CONFLICT(id) DO NOTHING
                    """)) {
                statement.setString(1, DemoSavedItinerary.DATE.toString());
                statement.setString(2, DemoSavedItinerary.SUMMARY);
                statement.executeUpdate();
            }
            createDemoItineraryIfPresent(connection);
            seedTransferDemo(connection);
            connection.commit();
        }
    }

    private void createDemoItineraryIfPresent(Connection connection) throws SQLException {
        try (var statement = connection.prepareStatement("""
                INSERT INTO saved_trip_itineraries (trip_id, rules_json, plan_json)
                SELECT id, CASE WHEN itinerary = ? THEN ? ELSE ? END, ? FROM saved_trips
                WHERE id = 1 AND owner_email = 'traveler@example.test'
                    AND title = 'Một ngày ở Đà Nẵng' AND trip_date = ? AND itinerary IN (?, ?)
                ON CONFLICT(trip_id) DO NOTHING
                """)) {
            statement.setString(1, DemoSavedItinerary.LEGACY_SUMMARY);
            statement.setString(2, JSON.writeValueAsString(DemoSavedItinerary.LEGACY_RULES));
            statement.setString(3, JSON.writeValueAsString(DemoSavedItinerary.RULES));
            statement.setString(4, JSON.writeValueAsString(DemoSavedItinerary.PLAN));
            statement.setString(5, DemoSavedItinerary.DATE.toString());
            statement.setString(6, DemoSavedItinerary.SUMMARY);
            statement.setString(7, DemoSavedItinerary.LEGACY_SUMMARY);
            statement.executeUpdate();
        }
    }

    private void seedTransferDemo(Connection connection) throws SQLException {
        try (var trip = connection.prepareStatement("""
                INSERT INTO saved_trips (id, owner_email, title, trip_date, itinerary)
                VALUES (?, 'traveler@example.test', ?, ?, ?)
                ON CONFLICT(id) DO NOTHING
                """)) {
            trip.setLong(1, DemoSavedItinerary.TRANSFER_TRIP_ID);
            trip.setString(2, DemoSavedItinerary.TRANSFER_TITLE);
            trip.setString(3, DemoSavedItinerary.DATE.toString());
            trip.setString(4, DemoSavedItinerary.SUMMARY);
            if (trip.executeUpdate() == 0) return;
        }
        try (var itinerary = connection.prepareStatement("""
                INSERT INTO saved_trip_itineraries (trip_id, rules_json, plan_json) VALUES (?, ?, ?)
                """)) {
            itinerary.setLong(1, DemoSavedItinerary.TRANSFER_TRIP_ID);
            itinerary.setString(2, JSON.writeValueAsString(DemoSavedItinerary.TRANSFER_RULES));
            itinerary.setString(3, JSON.writeValueAsString(DemoSavedItinerary.TRANSFER_PLAN));
            itinerary.executeUpdate();
        }
    }

    @Override
    public boolean createTraveler(String email, String password) {
        try (var connection = dataSource.getConnection()) {
            return insertAccount(connection, email, Role.TRAVELER, password);
        } catch (SQLException exception) {
            throw new IllegalStateException("Account storage unavailable", exception);
        }
    }

    private boolean insertAccount(Connection connection, String email, Role role, String password) throws SQLException {
        try (var statement = connection.prepareStatement("""
                INSERT INTO accounts (email, role, password_hash) VALUES (?, ?, ?)
                ON CONFLICT(email) DO NOTHING
                """)) {
            statement.setString(1, email);
            statement.setString(2, role.name());
            statement.setString(3, PasswordHash.encode(password));
            return statement.executeUpdate() == 1;
        }
    }

    @Override
    public Optional<AccountIdentity> authenticate(String email, String password) {
        String hash = missingAccountHash;
        AccountIdentity identity = null;
        try (var connection = dataSource.getConnection();
             var statement = connection.prepareStatement("SELECT role, password_hash FROM accounts WHERE email = ?")) {
            statement.setString(1, email);
            try (var result = statement.executeQuery()) {
                if (result.next()) {
                    hash = result.getString("password_hash");
                    identity = new AccountIdentity(email, Role.valueOf(result.getString("role")));
                }
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("Account storage unavailable", exception);
        }
        return PasswordHash.matches(password, hash) ? Optional.ofNullable(identity) : Optional.empty();
    }

    @Override
    public List<SavedTrip> findByOwner(String email) {
        try (var connection = dataSource.getConnection();
             var statement = connection.prepareStatement("""
                     SELECT t.id, t.title, t.trip_date, coalesce(i.summary, t.itinerary) AS itinerary,
                            i.trip_id IS NOT NULL AS editable, coalesce(i.status, 'SUMMARY') AS status
                     FROM saved_trips t LEFT JOIN saved_trip_itineraries i ON i.trip_id = t.id
                     WHERE t.owner_email = ? ORDER BY t.trip_date, t.id
                     """)) {
            statement.setString(1, email);
            try (var result = statement.executeQuery()) {
                var trips = new ArrayList<SavedTrip>();
                while (result.next()) {
                    trips.add(readTrip(result));
                }
                return List.copyOf(trips);
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("Saved trip storage unavailable", exception);
        }
    }

    @Override
    public Optional<SavedTrip> findByOwnerAndId(String email, long id) {
        try (var connection = dataSource.getConnection();
             var statement = connection.prepareStatement("""
                     SELECT t.id, t.title, t.trip_date, coalesce(i.summary, t.itinerary) AS itinerary,
                            i.trip_id IS NOT NULL AS editable, coalesce(i.status, 'SUMMARY') AS status
                     FROM saved_trips t LEFT JOIN saved_trip_itineraries i ON i.trip_id = t.id
                     WHERE t.owner_email = ? AND t.id = ?
                     """)) {
            statement.setString(1, email);
            statement.setLong(2, id);
            try (var result = statement.executeQuery()) {
                return result.next() ? Optional.of(readTrip(result)) : Optional.empty();
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("Saved trip storage unavailable", exception);
        }
    }

    @Override
    public Optional<SavedItinerary> findItinerary(String email, long tripId) {
        try (var connection = dataSource.getConnection();
             var statement = connection.prepareStatement("""
                     SELECT t.title, i.revision, i.status, i.rules_json, i.plan_json
                     FROM saved_trip_itineraries i JOIN saved_trips t ON t.id = i.trip_id
                     WHERE t.owner_email = ? AND t.id = ?
                     """)) {
            statement.setString(1, email);
            statement.setLong(2, tripId);
            try (var result = statement.executeQuery()) {
                if (!result.next()) return Optional.empty();
                return Optional.of(new SavedItinerary(tripId, result.getString("title"), result.getLong("revision"),
                        SavedItinerary.Status.valueOf(result.getString("status")),
                        JSON.readValue(result.getString("rules_json"), SavedItinerary.Rules.class),
                        JSON.readValue(result.getString("plan_json"), PLAN_TYPE)));
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("Saved itinerary storage unavailable", exception);
        }
    }

    @Override
    public Optional<SavedTrip> updateOwnedTrip(String email, SavedTrip trip) {
        try (var connection = dataSource.getConnection();
             var statement = connection.prepareStatement("""
                     UPDATE saved_trips SET title = ?, trip_date = ?, itinerary = ?
                     WHERE owner_email = ? AND id = ?
                     """)) {
            statement.setString(1, trip.title());
            statement.setString(2, trip.date().toString());
            statement.setString(3, trip.itinerary());
            statement.setString(4, email);
            statement.setLong(5, trip.id());
            return statement.executeUpdate() == 1 ? Optional.of(trip) : Optional.empty();
        } catch (SQLException exception) {
            throw new IllegalStateException("Saved trip storage unavailable", exception);
        }
    }

    private static SavedTrip readTrip(ResultSet result) throws SQLException {
        return new SavedTrip(result.getLong("id"), result.getString("title"),
                LocalDate.parse(result.getString("trip_date")), result.getString("itinerary"),
                result.getBoolean("editable"), SavedTrip.Status.valueOf(result.getString("status")));
    }

    @Override
    public boolean updateItinerary(String email, long tripId, long revision, List<PlanDay> plan, String summary) {
        try (var connection = dataSource.getConnection();
             var statement = connection.prepareStatement("""
                     UPDATE saved_trip_itineraries
                     SET plan_json = ?, summary = ?, status = 'DRAFT', revision = revision + 1
                     WHERE trip_id = ? AND revision = ?
                       AND EXISTS (SELECT 1 FROM saved_trips WHERE id = ? AND owner_email = ?)
                     """)) {
            statement.setString(1, JSON.writeValueAsString(plan));
            statement.setString(2, summary);
            statement.setLong(3, tripId);
            statement.setLong(4, revision);
            statement.setLong(5, tripId);
            statement.setString(6, email);
            return statement.executeUpdate() == 1;
        } catch (SQLException exception) {
            throw new IllegalStateException("Saved itinerary storage unavailable", exception);
        }
    }

    @Override
    public boolean confirmItinerary(String email, long tripId, long revision) {
        try (var connection = dataSource.getConnection();
             var statement = connection.prepareStatement("""
                     UPDATE saved_trip_itineraries
                     SET status = 'CONFIRMED', revision = revision + 1
                     WHERE trip_id = ? AND revision = ?
                       AND EXISTS (SELECT 1 FROM saved_trips WHERE id = ? AND owner_email = ?)
                     """)) {
            statement.setLong(1, tripId);
            statement.setLong(2, revision);
            statement.setLong(3, tripId);
            statement.setString(4, email);
            return statement.executeUpdate() == 1;
        } catch (SQLException exception) {
            throw new IllegalStateException("Saved itinerary storage unavailable", exception);
        }
    }

    private static void ensureItineraryStatusColumn(java.sql.Statement statement) throws SQLException {
        boolean hasStatus = false;
        try (var columns = statement.executeQuery("PRAGMA table_info(saved_trip_itineraries)")) {
            while (columns.next()) {
                if ("status".equalsIgnoreCase(columns.getString("name"))) {
                    hasStatus = true;
                    break;
                }
            }
        }
        if (!hasStatus) {
            statement.executeUpdate("ALTER TABLE saved_trip_itineraries ADD COLUMN status TEXT NOT NULL DEFAULT 'DRAFT'");
        }
    }
}
