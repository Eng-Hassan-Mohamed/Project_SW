package db;

/**
 * Abstraction for database transaction lifecycle (DIP).
 * Allows services to remain testable without a live SQL Server connection.
 */
public interface TransactionManager {
    boolean isConnected();
    void beginTransaction();
    void commit();
    void rollback();
}
