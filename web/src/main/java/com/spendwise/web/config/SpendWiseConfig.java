package com.spendwise.web.config;

import budget.BudgetManager;
import budget.CategoryManager;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import persistence.DatabaseConfig;
import persistence.RepositoryFactory;
import persistence.SpendWiseRepository;
import transaction.TransactionManager;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

@Configuration
public class SpendWiseConfig {

    @Value("${spendwise.storage.data-dir:}")
    private String configuredDataDir;

    @Value("${spendwise.storage.properties-path:}")
    private String configuredPropertiesPath;

    @Bean
    public SpendWiseRepository spendWiseRepository() {
        Path propsPath = resolvePropertiesPath();
        DatabaseConfig loaded = (propsPath != null)
                ? DatabaseConfig.load(propsPath)
                : DatabaseConfig.load();

        String dataDir = resolveDataDir(loaded.getDataDir());
        DatabaseConfig effective = new DatabaseConfig(
                loaded.getStorageMode(),
                loaded.getUrl(),
                loaded.getUser(),
                loaded.getPassword(),
                dataDir
        );
        return RepositoryFactory.createRepository(effective);
    }

    @Bean
    public CategoryManager categoryManager(SpendWiseRepository repository) {
        CategoryManager manager = new CategoryManager();
        manager.setRepository(repository);
        manager.loadFromRepository();
        manager.ensureDefaultCategories();
        return manager;
    }

    @Bean
    public TransactionManager transactionManager(SpendWiseRepository repository) {
        TransactionManager manager = new TransactionManager();
        manager.setRepository(repository);
        manager.loadFromRepository();
        return manager;
    }

    @Bean
    public BudgetManager budgetManager(SpendWiseRepository repository, TransactionManager transactionManager) {
        BudgetManager manager = new BudgetManager();
        manager.setRepository(repository);
        manager.loadFromRepository();
        manager.syncExpensesFromTransactions(transactionManager.getAllTransactions());
        return manager;
    }

    private Path resolvePropertiesPath() {
        if (configuredPropertiesPath != null && !configuredPropertiesPath.trim().isEmpty()) {
            return Paths.get(configuredPropertiesPath.trim());
        }
        Path local = Paths.get("db.properties");
        if (Files.exists(local)) return local;
        Path parent = Paths.get("..", "db.properties");
        if (Files.exists(parent)) return parent;
        return null;
    }

    private String resolveDataDir(String defaultDir) {
        String envDir = System.getenv("SPENDWISE_DATA_DIR");
        if (envDir != null && !envDir.trim().isEmpty()) {
            return envDir.trim();
        }
        if (configuredDataDir != null && !configuredDataDir.trim().isEmpty()) {
            return configuredDataDir.trim();
        }
        // When launched from web/, share the root ../data directory if present
        Path parentSrc = Paths.get("..", "src");
        Path parentData = Paths.get("..", "data");
        if (Files.isDirectory(parentSrc) && (Files.isDirectory(parentData) || !Files.exists(Paths.get("data")))) {
            return parentData.normalize().toString();
        }
        return defaultDir;
    }
}
