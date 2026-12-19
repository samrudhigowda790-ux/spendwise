import analytics.AnalyticsManager;
import analytics.CategoryAnalysis;
import analytics.MonthlySummary;
import analytics.SavingsCalculator;
import budget.Budget;
import budget.BudgetManager;
import budget.Category;
import budget.CategoryManager;
import persistence.DatabaseConfig;
import persistence.DatabaseConnectionManager;
import persistence.FileRepository;
import persistence.PersistenceException;
import persistence.RepositoryFactory;
import persistence.SpendWiseRepository;
import transaction.Expense;
import transaction.Income;
import transaction.Transaction;
import transaction.TransactionManager;
import transaction.TransactionType;
import validation.InputValidator;
import validation.ValidationException;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

public class SpendWiseIntegrationTest {

    private static int passed = 0;
    private static int failed = 0;

    public static void main(String[] args) throws Exception {
        System.out.println("=== Running SpendWise Integration & Module D Tests ===");

        testValidationRules();
        testDatabaseConfigAndErrorHandling();
        testCrudAnalyticsAndRestartPersistence();

        System.out.println("\n=== Test Summary ===");
        System.out.println("Passed: " + passed);
        System.out.println("Failed: " + failed);
        if (failed > 0) {
            System.exit(1);
        }
    }

    private static void testValidationRules() {
        System.out.println("\n[Test 1] Validation Rules");
        assertEqual(150.56, InputValidator.validatePositiveAmount(150.555, "Amount"), "Rounds to 2 decimals");
        assertThrows(ValidationException.class, () -> InputValidator.validatePositiveAmount(0, "Amount"), "Rejects zero amount");
        assertThrows(ValidationException.class, () -> InputValidator.validatePositiveAmount(-10, "Amount"), "Rejects negative amount");
        assertThrows(ValidationException.class, () -> InputValidator.parsePositiveAmount("abc", "Amount"), "Rejects non-numeric amount");
        assertThrows(ValidationException.class, () -> InputValidator.validateRequiredText("   ", "Category"), "Rejects blank text");
        assertEqual(LocalDate.of(2026, 12, 19), InputValidator.parseDate("2026-12-19", false), "Parses valid date");
        assertThrows(ValidationException.class, () -> InputValidator.parseDate("19-12-2026", false), "Rejects bad date format");
        assertEqual("2026-12", InputValidator.validateMonthString("2026-12"), "Parses valid YYYY-MM month");
        assertThrows(ValidationException.class, () -> InputValidator.validateMonthString("December"), "Rejects invalid month");
        assertEqual(TransactionType.INCOME, InputValidator.parseTransactionType("income"), "Parses INCOME case-insensitively");
        assertThrows(ValidationException.class, () -> InputValidator.parseTransactionType("TRANSFER"), "Rejects invalid type");
        assertThrows(ValidationException.class, () -> InputValidator.validateCategoryExists("Unknown", false), "Rejects missing category");
        assertThrows(ValidationException.class, () -> InputValidator.parsePositiveId("-5", "ID"), "Rejects non-positive ID");
    }

    private static void testDatabaseConfigAndErrorHandling() {
        System.out.println("\n[Test 2] Database Config & Error Handling");
        DatabaseConfig emptyMysqlConfig = new DatabaseConfig("mysql", "", "", "", "data");
        assertTrue(!emptyMysqlConfig.hasCredentials(), "No hardcoded credentials in DatabaseConfig");

        DatabaseConnectionManager connMgr = new DatabaseConnectionManager(emptyMysqlConfig);
        assertTrue(!connMgr.testConnection(), "testConnection returns false when unconfigured");

        assertThrows(PersistenceException.class,
                () -> RepositoryFactory.createRepository(emptyMysqlConfig),
                "MySQL mode throws PersistenceException when driver/connection unavailable");

        DatabaseConfig autoConfig = new DatabaseConfig("auto", "", "", "", "build-test-data");
        SpendWiseRepository autoRepo = RepositoryFactory.createRepository(autoConfig);
        assertTrue(autoRepo instanceof FileRepository, "Auto mode falls back to FileRepository when MySQL unavailable");
        deleteDirectoryQuietly(Path.of("build-test-data"));
    }

    private static void testCrudAnalyticsAndRestartPersistence() throws IOException {
        System.out.println("\n[Test 3] CRUD, Budgets, Analytics & Restart Persistence");
        Path tempDir = Files.createTempDirectory("spendwise-test-");
        try {
            SpendWiseRepository repo1 = new FileRepository(tempDir.toString());

            CategoryManager catMgr1 = new CategoryManager();
            BudgetManager budgetMgr1 = new BudgetManager();
            TransactionManager txMgr1 = new TransactionManager();
            catMgr1.setRepository(repo1);
            budgetMgr1.setRepository(repo1);
            txMgr1.setRepository(repo1);

            // Categories
            catMgr1.addCategory(new Category(1, "Salary", "INCOME"));
            catMgr1.addCategory(new Category(2, "Food", "EXPENSE"));
            catMgr1.addCategory(new Category(3, "Rent", "EXPENSE"));
            assertTrue(catMgr1.categoryExists("Food"), "Category Food exists");
            assertTrue(catMgr1.categoryExistsForType("Salary", "INCOME"), "Category Salary has type INCOME");

            // Budgets
            budgetMgr1.addBudget(new Budget("Food", 1000.0, "2026-12"));
            budgetMgr1.addBudget(new Budget("Rent", 5000.0, "2026-12"));

            // Transactions (Income & Expense)
            Income salary = new Income(50000.0, "Salary", LocalDate.of(2026, 12, 1), "Dec Salary", "Employer", true);
            Expense lunch = new Expense(600.0, "Food", LocalDate.of(2026, 12, 10), "Lunch", "UPI", "Cafe");
            Expense dinner = new Expense(650.0, "Food", LocalDate.of(2026, 12, 15), "Team Dinner", "Card", "Bistro");
            Expense rent = new Expense(5000.0, "Rent", LocalDate.of(2026, 12, 5), "Monthly Rent", "NetBanking", "Landlord");

            txMgr1.addTransaction(salary);
            txMgr1.addTransaction(lunch);
            txMgr1.addTransaction(dinner);
            txMgr1.addTransaction(rent);

            // Sync & check budget exceeded
            budgetMgr1.syncExpensesFromTransactions(txMgr1.getAllTransactions());
            Budget foodBudget = budgetMgr1.getBudget("Food", "2026-12");
            assertEqual(1250.0, foodBudget.getTotalExpense(), "Food budget synced to 1250.0");
            assertEqual(-250.0, foodBudget.getRemainingBudget(), "Food budget exceeded by 250.0");

            // Edit transaction & verify persistence + sync
            Expense updatedLunch = new Expense(lunch.getId(), 300.0, "Food", LocalDate.of(2026, 12, 10),
                    "Updated Lunch", "UPI", "Cafe");
            assertTrue(txMgr1.replaceTransaction(updatedLunch), "Transaction updated");
            budgetMgr1.syncExpensesFromTransactions(txMgr1.getAllTransactions());
            assertEqual(950.0, budgetMgr1.getBudget("Food", "2026-12").getTotalExpense(), "Food budget updated after edit");

            // Edit budget
            budgetMgr1.editBudget("Food", "2026-12", 1500.0);
            assertEqual(1500.0, budgetMgr1.getBudget("Food", "2026-12").getBudgetAmount(), "Food budget amount updated");

            // Simulate application restart with fresh managers & repository
            SpendWiseRepository repo2 = new FileRepository(tempDir.toString());
            CategoryManager catMgr2 = new CategoryManager();
            BudgetManager budgetMgr2 = new BudgetManager();
            TransactionManager txMgr2 = new TransactionManager();
            catMgr2.setRepository(repo2);
            budgetMgr2.setRepository(repo2);
            txMgr2.setRepository(repo2);

            catMgr2.loadFromRepository();
            budgetMgr2.loadFromRepository();
            txMgr2.loadFromRepository();
            budgetMgr2.syncExpensesFromTransactions(txMgr2.getAllTransactions());

            assertEqual(3, catMgr2.getAllCategories().size(), "3 categories retained after restart");
            assertEqual(2, budgetMgr2.getBudgets().size(), "2 budgets retained after restart");
            assertEqual(4, txMgr2.size(), "4 transactions retained after restart");
            assertEqual(950.0, budgetMgr2.getBudget("Food", "2026-12").getTotalExpense(),
                    "Budget spending retained & synced after restart");
            assertEqual(1500.0, budgetMgr2.getBudget("Food", "2026-12").getBudgetAmount(),
                    "Edited budget amount retained after restart");

            // Analytics verification
            List<Transaction> loaded = txMgr2.getAllTransactions();
            double totalInc = SavingsCalculator.calculateTotalIncome(loaded);
            double totalExp = SavingsCalculator.calculateTotalExpense(loaded);
            double savings = SavingsCalculator.calculateSavings(totalInc, totalExp);
            assertEqual(50000.0, totalInc, "Analytics total income");
            assertEqual(5950.0, totalExp, "Analytics total expense");
            assertEqual(44050.0, savings, "Analytics net savings");

            Map<String, Double> catTotals = CategoryAnalysis.calculateCategoryTotals(loaded, TransactionType.EXPENSE);
            assertEqual(950.0, catTotals.get("Food").doubleValue(), "Category analysis Food total");
            assertEqual(5000.0, catTotals.get("Rent").doubleValue(), "Category analysis Rent total");

            // Run report output methods to verify no runtime exceptions
            AnalyticsManager.displayFullMonthlyReport(loaded, YearMonth.of(2026, 12));
            MonthlySummary.displayOverallSummary(loaded);

            // Delete transaction & verify
            assertTrue(txMgr2.deleteTransaction(dinner.getId()), "Delete transaction succeeds");
            txMgr2.loadFromRepository();
            assertEqual(3, txMgr2.size(), "Deletion persisted across reload");
        } finally {
            deleteDirectoryQuietly(tempDir);
        }
    }

    private static void assertTrue(boolean condition, String name) {
        if (condition) {
            passed++;
            System.out.println("  PASS: " + name);
        } else {
            failed++;
            System.out.println("  FAIL: " + name);
        }
    }

    private static void assertEqual(Object expected, Object actual, String name) {
        boolean eq = (expected == null) ? (actual == null) : expected.equals(actual);
        if (eq) {
            passed++;
            System.out.println("  PASS: " + name);
        } else {
            failed++;
            System.out.println("  FAIL: " + name + " (expected=" + expected + ", actual=" + actual + ")");
        }
    }

    private static void assertEqual(double expected, double actual, String name) {
        if (Math.abs(expected - actual) < 0.001) {
            passed++;
            System.out.println("  PASS: " + name);
        } else {
            failed++;
            System.out.println("  FAIL: " + name + " (expected=" + expected + ", actual=" + actual + ")");
        }
    }

    private static void assertThrows(Class<? extends Throwable> expectedType, Runnable action, String name) {
        try {
            action.run();
            failed++;
            System.out.println("  FAIL: " + name + " (expected " + expectedType.getSimpleName() + " but nothing thrown)");
        } catch (Throwable t) {
            if (expectedType.isInstance(t)) {
                passed++;
                System.out.println("  PASS: " + name);
            } else {
                failed++;
                System.out.println("  FAIL: " + name + " (expected " + expectedType.getSimpleName()
                        + ", got " + t.getClass().getSimpleName() + ")");
            }
        }
    }

    private static void deleteDirectoryQuietly(Path dir) {
        if (dir == null || !Files.exists(dir)) return;
        try {
            Files.walk(dir)
                    .sorted(Comparator.reverseOrder())
                    .forEach(p -> {
                        try {
                            Files.deleteIfExists(p);
                        } catch (IOException ignored) {
                        }
                    });
        } catch (IOException ignored) {
        }
    }
}
