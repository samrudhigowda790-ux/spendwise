package persistence;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * Manages JDBC connections to the MySQL database.
 */
public class DatabaseConnectionManager {

    private static final String MYSQL_DRIVER_CLASS = "com.mysql.cj.jdbc.Driver";
    private final DatabaseConfig config;

    public DatabaseConnectionManager(DatabaseConfig config) {
        if (config == null) {
            throw new IllegalArgumentException("DatabaseConfig cannot be null.");
        }
        this.config = config;
    }

    public boolean isDriverAvailable() {
        try {
            Class.forName(MYSQL_DRIVER_CLASS);
            return true;
        } catch (ClassNotFoundException e) {
            return false;
        }
    }

    public Connection getConnection() throws SQLException {
        if (!config.hasCredentials()) {
            throw new PersistenceException(
                    "Database user is not configured. Set SPENDWISE_DB_USER/SPENDWISE_DB_PASSWORD "
                            + "or configure db.properties.");
        }
        if (!isDriverAvailable()) {
            throw new PersistenceException(
                    "MySQL JDBC driver (" + MYSQL_DRIVER_CLASS + ") not found on classpath.");
        }
        return DriverManager.getConnection(config.getUrl(), config.getUser(), config.getPassword());
    }

    public boolean testConnection() {
        if (!config.hasCredentials() || !isDriverAvailable()) {
            return false;
        }
        try (Connection conn = getConnection()) {
            return conn != null && conn.isValid(2);
        } catch (SQLException | PersistenceException e) {
            return false;
        }
    }

    public DatabaseConfig getConfig() {
        return config;
    }
}
