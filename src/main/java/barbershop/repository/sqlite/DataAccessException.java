package barbershop.repository.sqlite;

// Thrown when something goes wrong with the database
public class DataAccessException extends RuntimeException {
    public DataAccessException(String message, Throwable cause) {
        super(message, cause);
    }
}
