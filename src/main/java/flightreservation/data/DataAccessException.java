package flightreservation.data;

/** Unchecked wrapper for SQL failures so upper layers do not depend on java.sql. */
public class DataAccessException extends RuntimeException {
    public DataAccessException(String message, Throwable cause) {
        super(message, cause);
    }
}
