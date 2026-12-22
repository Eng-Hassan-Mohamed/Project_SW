package db;

/**
 * Default TransactionManager backed by the static SQL Server Database helper.
 */
public class DatabaseTransactionManager implements TransactionManager {

    @Override
    public boolean isConnected() {
        return Database.isConnected();
    }

    @Override
    public void beginTransaction() {
        Database.beginTransaction();
    }

    @Override
    public void commit() {
        Database.commit();
    }

    @Override
    public void rollback() {
        Database.rollback();
    }
}
