package io.github.maksymilianlubieniecki.barbershop.repository.sqlite;

/**
 * Wraps the checked {@link java.sql.SQLException} so code outside the
 * database layer doesn't need to know SQL is involved.
 */
public class DataAccessException extends RuntimeException {
    public DataAccessException(String message, Throwable cause) {
        super(message, cause);
    }
}
