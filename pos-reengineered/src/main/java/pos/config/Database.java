package pos.config;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.function.Supplier;

import pos.repository.DataAccessException;
import pos.repository.TransactionRunner;

/**
 * Single shared JDBC connection for this single-user desktop application
 * (Singleton per URL) plus unit-of-work support.
 *
 * Legacy: each *Manager rewrote its own .dat file independently, so a crash
 * half-way through a checkout could leave stock, points and transactions
 * inconsistent. {@link #inTransaction(Supplier)} makes the checkout atomic.
 */
public final class Database implements TransactionRunner {
    private static Database instance;
    private final Connection connection;

    private Database(String url) {
        try {
            connection = DriverManager.getConnection(url);
            try (Statement s = connection.createStatement()) {
                s.execute("PRAGMA foreign_keys = ON");
            }
        } catch (SQLException e) {
            throw new DataAccessException("Cannot open database " + url, e);
        }
    }

    public static synchronized Database getInstance(AppConfig config) {
        if (instance == null) instance = new Database(config.get("db.url"));
        return instance;
    }

    /** Separate instance (e.g. in-memory DB for tests). */
    public static Database open(String url) {
        return new Database(url);
    }

    public Connection connection() {
        return connection;
    }

    /**
     * Checks that the database was created by the Data Restructuring migration
     * (database/migrate.py). The schema is owned by that phase, not by this code.
     */
    public void requireSchema() {
        try (Statement s = connection.createStatement();
             var rs = s.executeQuery("SELECT COUNT(*) FROM sqlite_master WHERE type = 'table' AND name = 'store_keeper'")) {
            if (rs.next() && rs.getInt(1) == 1) return;
        } catch (SQLException e) {
            throw new DataAccessException("Cannot inspect database", e);
        }
        throw new IllegalStateException("Database is empty. From the repository root run:\n"
                + "  python database/migrate.py data-sample pos.db");
    }

    @Override
    public <T> T inTransaction(Supplier<T> work) {
        try {
            boolean previous = connection.getAutoCommit();
            connection.setAutoCommit(false);
            try {
                T result = work.get();
                connection.commit();
                return result;
            } catch (RuntimeException e) {
                connection.rollback();
                throw e;
            } finally {
                connection.setAutoCommit(previous);
            }
        } catch (SQLException e) {
            throw new DataAccessException("Transaction failed", e);
        }
    }
}
