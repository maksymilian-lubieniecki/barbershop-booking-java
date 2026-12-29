package barbershop.repository.sqlite;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

// Opens the database and creates the tables if they are missing
public final class Database implements AutoCloseable {

    private static final String[] SCHEMA = {
            """
            CREATE TABLE IF NOT EXISTS users (
                id            INTEGER PRIMARY KEY AUTOINCREMENT,
                username      TEXT NOT NULL UNIQUE COLLATE NOCASE,
                password_hash TEXT NOT NULL,
                role          TEXT NOT NULL,
                full_name     TEXT NOT NULL
            )""",
            """
            CREATE TABLE IF NOT EXISTS employees (
                user_id      INTEGER PRIMARY KEY REFERENCES users(id),
                phone        TEXT NOT NULL DEFAULT '',
                email        TEXT NOT NULL DEFAULT '',
                date_made    TEXT NOT NULL,
                wage_pence   INTEGER NOT NULL DEFAULT 0,
                hours_worked INTEGER NOT NULL DEFAULT 0
            )""",
            """
            CREATE TABLE IF NOT EXISTS clients (
                id    INTEGER PRIMARY KEY AUTOINCREMENT,
                name  TEXT NOT NULL,
                phone TEXT NOT NULL DEFAULT '',
                email TEXT NOT NULL DEFAULT ''
            )""",
            """
            CREATE TABLE IF NOT EXISTS treatments (
                id               INTEGER PRIMARY KEY AUTOINCREMENT,
                name             TEXT NOT NULL,
                duration_minutes INTEGER NOT NULL,
                price_pence      INTEGER NOT NULL
            )""",
            """
            CREATE TABLE IF NOT EXISTS appointments (
                id               INTEGER PRIMARY KEY AUTOINCREMENT,
                client_id        INTEGER NOT NULL REFERENCES clients(id),
                barber_id        INTEGER NOT NULL REFERENCES users(id),
                treatment_id     INTEGER NOT NULL REFERENCES treatments(id),
                start            TEXT NOT NULL,
                duration_minutes INTEGER NOT NULL,
                price_pence      INTEGER NOT NULL,
                status           TEXT NOT NULL
            )""",
            "CREATE INDEX IF NOT EXISTS idx_appointments_start ON appointments(start)"
    };

    private final Connection connection;

    public Database(String jdbcUrl) {
        try {
            connection = DriverManager.getConnection(jdbcUrl);
            try (Statement statement = connection.createStatement()) {
                statement.execute("PRAGMA foreign_keys = ON");
                for (String sql : SCHEMA) {
                    statement.execute(sql);
                }
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not open database " + jdbcUrl, e);
        }
    }

    public static Database file(String path) {
        return new Database("jdbc:sqlite:" + path);
    }

    public static Database inMemory() {
        return new Database("jdbc:sqlite::memory:");
    }

    Connection connection() {
        return connection;
    }

    public boolean isEmpty() {
        try (Statement statement = connection.createStatement();
             var rs = statement.executeQuery("SELECT COUNT(*) FROM users")) {
            return rs.getInt(1) == 0;
        } catch (SQLException e) {
            throw new DataAccessException("Could not count users", e);
        }
    }

    // Saves everything the action does, or nothing at all if it fails part way
    public void allOrNothing(Runnable action) {
        try {
            connection.setAutoCommit(false);
            try {
                action.run();
                connection.commit();
            } catch (RuntimeException e) {
                connection.rollback();
                throw e;
            } finally {
                connection.setAutoCommit(true);
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not save to the database", e);
        }
    }

    @Override
    public void close() {
        try {
            connection.close();
        } catch (SQLException e) {
            throw new DataAccessException("Could not close database", e);
        }
    }
}
