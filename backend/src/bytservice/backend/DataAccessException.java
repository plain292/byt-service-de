package bytservice.backend;

/** Ошибка при обращении к базе данных (недоступна база, отказ триггера, нарушение ограничения). */
public class DataAccessException extends RuntimeException {
    public DataAccessException(String message, Throwable cause) {
        super(message, cause);
    }

    public DataAccessException(String message) {
        super(message);
    }
}
