package persistence;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Properties;

/**
 * Loads database and storage configuration from environment variables or db.properties.
 * Never stores hardcoded credentials.
 */
public class DatabaseConfig {

    public static final String DEFAULT_URL =
            "jdbc:mysql://localhost:3306/spendwise?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC";
    public static final String DEFAULT_DATA_DIR = "data";

    private final String storageMode;
    private final String url;
    private final String user;
    private final String password;
    private final String dataDir;

    public DatabaseConfig(String storageMode, String url, String user, String password, String dataDir) {
        this.storageMode = (storageMode == null || storageMode.trim().isEmpty())
                ? "auto" : storageMode.trim().toLowerCase();
        this.url = (url == null || url.trim().isEmpty()) ? DEFAULT_URL : url.trim();
        this.user = (user == null) ? "" : user.trim();
        this.password = (password == null) ? "" : password;
        this.dataDir = (dataDir == null || dataDir.trim().isEmpty()) ? DEFAULT_DATA_DIR : dataDir.trim();
    }

    public static DatabaseConfig load() {
        return load(Paths.get("db.properties"));
    }

    public static DatabaseConfig load(Path propertiesPath) {
        Properties props = new Properties();
        if (propertiesPath != null && Files.exists(propertiesPath)) {
            try (InputStream in = Files.newInputStream(propertiesPath)) {
                props.load(in);
            } catch (IOException e) {
                throw new PersistenceException("Failed to read configuration file: " + propertiesPath, e);
            }
        }

        String mode = firstNonEmpty(System.getenv("SPENDWISE_STORAGE_MODE"), props.getProperty("storage.mode"), "auto");
        String url = firstNonEmpty(System.getenv("SPENDWISE_DB_URL"), props.getProperty("db.url"), DEFAULT_URL);
        String user = firstNonEmpty(System.getenv("SPENDWISE_DB_USER"), props.getProperty("db.user"), "");
        String password = firstNonNull(System.getenv("SPENDWISE_DB_PASSWORD"), props.getProperty("db.password"), "");
        String dataDir = firstNonEmpty(System.getenv("SPENDWISE_DATA_DIR"), props.getProperty("data.dir"), DEFAULT_DATA_DIR);

        return new DatabaseConfig(mode, url, user, password, dataDir);
    }

    private static String firstNonEmpty(String env, String prop, String fallback) {
        if (env != null && !env.trim().isEmpty()) return env.trim();
        if (prop != null && !prop.trim().isEmpty()) return prop.trim();
        return fallback;
    }

    private static String firstNonNull(String env, String prop, String fallback) {
        if (env != null) return env;
        if (prop != null) return prop;
        return fallback;
    }

    public String getStorageMode() {
        return storageMode;
    }

    public String getUrl() {
        return url;
    }

    public String getUser() {
        return user;
    }

    public String getPassword() {
        return password;
    }

    public String getDataDir() {
        return dataDir;
    }

    public boolean hasCredentials() {
        return !user.isEmpty();
    }
}
