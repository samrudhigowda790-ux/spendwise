package persistence;

/**
 * Creates the active SpendWiseRepository based on DatabaseConfig.
 */
public final class RepositoryFactory {

    private RepositoryFactory() {
    }

    public static SpendWiseRepository createRepository(DatabaseConfig config) {
        String mode = config.getStorageMode();

        if ("file".equals(mode)) {
            return new FileRepository(config.getDataDir());
        }

        DatabaseConnectionManager connMgr = new DatabaseConnectionManager(config);

        if ("mysql".equals(mode)) {
            if (!connMgr.isDriverAvailable()) {
                throw new PersistenceException(
                        "MySQL storage mode requested, but MySQL JDBC driver is not on the classpath.");
            }
            if (!connMgr.testConnection()) {
                throw new PersistenceException(
                        "MySQL storage mode requested, but connection to " + config.getUrl() + " failed.");
            }
            return new JdbcRepository(connMgr);
        }

        // Default 'auto' mode: use MySQL if configured and reachable; otherwise use FileRepository
        if (connMgr.testConnection()) {
            return new JdbcRepository(connMgr);
        }
        return new FileRepository(config.getDataDir());
    }
}
