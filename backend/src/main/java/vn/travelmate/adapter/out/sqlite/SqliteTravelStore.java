package vn.travelmate.adapter.out.sqlite;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.sqlite.SQLiteDataSource;
import vn.travelmate.application.port.out.AccountAuthenticator;
import vn.travelmate.application.port.out.SavedTripStore;
import vn.travelmate.application.port.out.TravelerAccountRegistration;
import vn.travelmate.domain.model.AccountIdentity;
import vn.travelmate.domain.model.AccountIdentity.Role;
import vn.travelmate.adapter.out.memory.InMemoryAttractionCatalog;
import vn.travelmate.domain.model.SavedTrip;

public final class SqliteTravelStore implements AccountAuthenticator, SavedTripStore, TravelerAccountRegistration {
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
            var museum = InMemoryAttractionCatalog.MUSEUM;
            try (var statement = connection.prepareStatement("""
                    INSERT INTO saved_trips (id, owner_email, title, trip_date, itinerary)
                    VALUES (1, 'traveler@example.test', 'Một ngày ở Đà Nẵng', '2027-06-05',
                            ?)
                    ON CONFLICT(id) DO NOTHING
                    """)) {
                statement.setString(1, "09:00 · " + museum.visitSnapshot());
                statement.executeUpdate();
            }
            connection.commit();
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
                     SELECT id, title, trip_date, itinerary FROM saved_trips
                     WHERE owner_email = ? ORDER BY trip_date, id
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
                     SELECT id, title, trip_date, itinerary FROM saved_trips
                     WHERE owner_email = ? AND id = ?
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
                LocalDate.parse(result.getString("trip_date")), result.getString("itinerary"));
    }
}
