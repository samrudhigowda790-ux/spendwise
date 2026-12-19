import analytics.AnalyticsManager;
import analytics.MonthlySummary;
import budget.Budget;
import budget.BudgetManager;
import budget.Category;
import budget.CategoryManager;
import persistence.DatabaseConfig;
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

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Optional;
import java.util.Scanner;

public class Main {

    static Scanner sc = new Scanner(System.in);

    public static double readPositiveAmount(String message) {
        while (true) {
            System.out.print(message);
            String raw = sc.nextLine();
            try {
                return InputValidator.parsePositiveAmount(raw, "Amount");
            } catch (ValidationException e) {
                System.out.println("Validation Error: " + e.getMessage());
            }
        }
    }

    public static String readText(String message) {
        while (true) {
            System.out.print(message);
            String raw = sc.nextLine();
            try {
                return InputValidator.validateRequiredText(raw, "Field");
            } catch (ValidationException e) {
                System.out.println("Validation Error: " + e.getMessage());
            }
        }
    }

    public static int readPositiveId(String message) {
        while (true) {
            System.out.print(message);
            String raw = sc.nextLine();
            try {
                return InputValidator.parsePositiveId(raw, "ID");
            } catch (ValidationException e) {
                System.out.println("Validation Error: " + e.getMessage());
            }
        }
    }

    public static LocalDate readDate(String message, boolean defaultToday) {
        while (true) {
            System.out.print(message);
            String raw = sc.nextLine();
            try {
                return InputValidator.parseDate(raw, defaultToday);
            } catch (ValidationException e) {
                System.out.println("Validation Error: " + e.getMessage());
            }
        }
    }

    public static YearMonth readMonth(String message) {
        while (true) {
            System.out.print(message);
            String raw = sc.nextLine();
            try {
                return InputValidator.parseMonth(raw);
            } catch (ValidationException e) {
                System.out.println("Validation Error: " + e.getMessage());
            }
        }
    }

    public static boolean readYesNo(String message, boolean defaultVal) {
        while (true) {
            System.out.print(message);
            String raw = sc.nextLine().trim().toLowerCase();
            if (raw.isEmpty()) return defaultVal;
            if (raw.equals("y") || raw.equals("yes")) return true;
            if (raw.equals("n") || raw.equals("no")) return false;
            System.out.println("Validation Error: Please enter y or n.");
        }
    }

    public static int readChoice() {
        while (true) {
            System.out.print("Enter your choice: ");
            String raw = sc.nextLine().trim();
            try {
                return Integer.parseInt(raw);
            } catch (NumberFormatException e) {
                System.out.println("Validation Error: Please enter a valid menu number.");
            }
        }
    }

    public static void main(String[] args) {
        SpendWiseRepository repository;
        try {
            DatabaseConfig config = DatabaseConfig.load();
            repository = RepositoryFactory.createRepository(config);
        } catch (PersistenceException e) {
            System.out.println("Storage initialization error: " + e.getMessage());
            return;
        }

        CategoryManager categoryManager = new CategoryManager();
        BudgetManager budgetManager = new BudgetManager();
        TransactionManager transactionManager = new TransactionManager();

        categoryManager.setRepository(repository);
        budgetManager.setRepository(repository);
        transactionManager.setRepository(repository);

        try {
            categoryManager.loadFromRepository();
            categoryManager.ensureDefaultCategories();
            budgetManager.loadFromRepository();
            transactionManager.loadFromRepository();
            budgetManager.syncExpensesFromTransactions(transactionManager.getAllTransactions());
        } catch (PersistenceException e) {
            System.out.println("Warning: Failed to load saved data: " + e.getMessage());
        }

        System.out.println("SpendWise initialized. Storage: " + repository.getBackendName());

        int choice;
        do {
            printMenu();
            choice = readChoice();

            try {
                switch (choice) {
                    case 1:
                        addIncomeFlow(categoryManager, transactionManager);
                        break;
                    case 2:
                        addExpenseFlow(categoryManager, budgetManager, transactionManager);
                        break;
                    case 3:
                        printTransactions(transactionManager.getAllTransactions());
                        break;
                    case 4:
                        filterTransactionsFlow(transactionManager);
                        break;
                    case 5:
                        editTransactionFlow(categoryManager, budgetManager, transactionManager);
                        break;
                    case 6:
                        deleteTransactionFlow(budgetManager, transactionManager);
                        break;
                    case 7:
                        addCategoryFlow(categoryManager);
                        break;
                    case 8:
                        categoryManager.viewCategories();
                        break;
                    case 9:
                        deleteCategoryFlow(categoryManager, budgetManager, transactionManager);
                        break;
                    case 10:
                        addBudgetFlow(categoryManager, budgetManager, transactionManager);
                        break;
                    case 11:
                        budgetManager.syncExpensesFromTransactions(transactionManager.getAllTransactions());
                        budgetManager.displayAllBudgets();
                        break;
                    case 12:
                        String editCat = readText("Enter Category: ");
                        String editMonth = readMonth("Enter Month (YYYY-MM): ").toString();
                        double newAmount = readPositiveAmount("Enter New Budget: ");
                        budgetManager.editBudget(editCat, editMonth, newAmount);
                        break;
                    case 13:
                        String delCat = readText("Enter Category: ");
                        String delMonth = readMonth("Enter Month (YYYY-MM): ").toString();
                        budgetManager.deleteBudget(delCat, delMonth);
                        break;
                    case 14:
                        String reportMonth = readMonth("Enter Month (YYYY-MM): ").toString();
                        budgetManager.syncExpensesFromTransactions(transactionManager.getAllTransactions());
                        budgetManager.displayMonthlyBudgets(reportMonth);
                        break;
                    case 15:
                        YearMonth analyticsMonth = readMonth("Enter Month (YYYY-MM): ");
                        AnalyticsManager.displayFullMonthlyReport(
                                transactionManager.getAllTransactions(), analyticsMonth);
                        break;
                    case 16:
                        MonthlySummary.displayOverallSummary(transactionManager.getAllTransactions());
                        break;
                    case 17:
                        String pctMonth = readMonth("Enter Month (YYYY-MM): ").toString();
                        budgetManager.syncExpensesFromTransactions(transactionManager.getAllTransactions());
                        budgetManager.displayBudgetPercentage(pctMonth);
                        break;
                    case 18:
                        String highMonth = readMonth("Enter Month (YYYY-MM): ").toString();
                        budgetManager.syncExpensesFromTransactions(transactionManager.getAllTransactions());
                        budgetManager.findHighestExpenseCategory(highMonth);
                        break;
                    case 0:
                        System.out.println("Thank you for using SpendWise!");
                        break;
                    default:
                        System.out.println("Invalid menu choice! Please select 0-18.");
                }
            } catch (PersistenceException | IllegalArgumentException e) {
                System.out.println("Error: " + e.getMessage());
            }

        } while (choice != 0);

        sc.close();
    }

    private static void printMenu() {
        System.out.println("\n===== SPENDWISE - PERSONAL EXPENSE TRACKER =====");
        System.out.println("--- Transactions ---");
        System.out.println("1.  Add Income");
        System.out.println("2.  Add Expense");
        System.out.println("3.  View All Transactions");
        System.out.println("4.  Filter Transactions (Type / Category / Month)");
        System.out.println("5.  Edit Transaction");
        System.out.println("6.  Delete Transaction");
        System.out.println("--- Categories & Budgets ---");
        System.out.println("7.  Add Category");
        System.out.println("8.  View Categories");
        System.out.println("9.  Delete Category");
        System.out.println("10. Add Monthly Budget");
        System.out.println("11. View All Budgets");
        System.out.println("12. Edit Budget");
        System.out.println("13. Delete Budget");
        System.out.println("14. View Monthly Budget Report");
        System.out.println("--- Summaries & Analytics ---");
        System.out.println("15. Monthly Financial Summary & Analytics");
        System.out.println("16. Overall Financial Summary");
        System.out.println("17. Budget Usage Percentage");
        System.out.println("18. Highest Expense Category");
        System.out.println("0.  Exit");
    }

    private static void addIncomeFlow(CategoryManager categoryManager, TransactionManager transactionManager) {
        System.out.print("Enter Income Category (Enter for General): ");
        String rawCat = sc.nextLine().trim();
        String category = rawCat.isEmpty() ? "General" : rawCat;
        InputValidator.validateCategoryExists(category, categoryManager.categoryExistsForType(category, "INCOME"));
        double amount = readPositiveAmount("Enter Income Amount: ");
        LocalDate date = readDate("Enter Date (YYYY-MM-DD, Enter for today): ", true);
        System.out.print("Enter Description (optional): ");
        String desc = sc.nextLine().trim();
        System.out.print("Enter Source (e.g., Employer, Enter for General): ");
        String source = sc.nextLine().trim();
        boolean recurring = readYesNo("Recurring? (y/n, default n): ", false);

        Transaction added = transactionManager.addTransaction(
                new Income(amount, category, date, desc, source, recurring));
        System.out.println("Income saved -> " + added);
    }

    private static void addExpenseFlow(CategoryManager categoryManager,
                                       BudgetManager budgetManager,
                                       TransactionManager transactionManager) {
        System.out.print("Enter Expense Category (Enter for General): ");
        String rawCat = sc.nextLine().trim();
        String category = rawCat.isEmpty() ? "General" : rawCat;
        InputValidator.validateCategoryExists(category, categoryManager.categoryExistsForType(category, "EXPENSE"));
        double amount = readPositiveAmount("Enter Expense Amount: ");
        LocalDate date = readDate("Enter Date (YYYY-MM-DD, Enter for today): ", true);
        System.out.print("Enter Description (optional): ");
        String desc = sc.nextLine().trim();
        System.out.print("Enter Payment Mode (UPI/Card/Cash/NetBanking): ");
        String mode = sc.nextLine().trim();
        System.out.print("Enter Vendor (optional): ");
        String vendor = sc.nextLine().trim();

        Transaction added = transactionManager.addTransaction(
                new Expense(amount, category, date, desc, mode, vendor));
        System.out.println("Expense saved -> " + added);

        budgetManager.syncExpensesFromTransactions(transactionManager.getAllTransactions());
        String txMonth = YearMonth.from(date).toString();
        Budget budget = budgetManager.getBudget(category, txMonth);
        if (budget != null) {
            System.out.println("\n--- Updated Budget Status ---");
            budget.displayBudget();
        }
    }

    private static void filterTransactionsFlow(TransactionManager transactionManager) {
        System.out.println("Filter by: (1) Income  (2) Expense  (3) Category  (4) Month");
        int sub = readChoice();
        switch (sub) {
            case 1:
                printTransactions(transactionManager.getByType(TransactionType.INCOME));
                break;
            case 2:
                printTransactions(transactionManager.getByType(TransactionType.EXPENSE));
                break;
            case 3:
                String cat = readText("Enter Category: ");
                printTransactions(transactionManager.getByCategory(cat));
                break;
            case 4:
                YearMonth ym = readMonth("Enter Month (YYYY-MM): ");
                printTransactions(transactionManager.getByMonth(ym.getYear(), ym.getMonthValue()));
                break;
            default:
                System.out.println("Invalid filter option.");
        }
    }

    private static void editTransactionFlow(CategoryManager categoryManager,
                                            BudgetManager budgetManager,
                                            TransactionManager transactionManager) {
        List<Transaction> all = transactionManager.getAllTransactions();
        printTransactions(all);
        if (all.isEmpty()) return;

        String id = readText("Enter Transaction ID to edit: ");
        Optional<Transaction> found = transactionManager.getTransactionById(id);
        if (found.isEmpty()) {
            System.out.println("Transaction not found: " + id);
            return;
        }

        Transaction current = found.get();
        System.out.println("Editing: " + current);

        System.out.print("New amount (Enter to keep " + current.getAmount() + "): ");
        String amtInput = sc.nextLine().trim();
        double amount = amtInput.isEmpty()
                ? current.getAmount()
                : InputValidator.parsePositiveAmount(amtInput, "Amount");

        System.out.print("New category (Enter to keep " + current.getCategory() + "): ");
        String catInput = sc.nextLine().trim();
        String category = catInput.isEmpty() ? current.getCategory() : catInput;
        InputValidator.validateCategoryExists(category, categoryManager.categoryExists(category));

        System.out.print("New date YYYY-MM-DD (Enter to keep " + current.getDate() + "): ");
        String dateInput = sc.nextLine().trim();
        LocalDate date = dateInput.isEmpty()
                ? current.getDate()
                : InputValidator.parseDate(dateInput, false);

        System.out.print("New description (Enter to keep \"" + current.getDescription() + "\"): ");
        String descInput = sc.nextLine().trim();
        String desc = descInput.isEmpty() ? current.getDescription() : descInput;

        Transaction updated;
        if (current instanceof Income) {
            Income inc = (Income) current;
            System.out.print("New source (Enter to keep " + inc.getSource() + "): ");
            String srcInput = sc.nextLine().trim();
            String source = srcInput.isEmpty() ? inc.getSource() : srcInput;
            boolean recurring = readYesNo(
                    "Recurring? y/n (Enter to keep " + inc.isRecurring() + "): ", inc.isRecurring());
            updated = new Income(inc.getId(), amount, category, date, desc, source, recurring);
        } else {
            Expense exp = (Expense) current;
            System.out.print("New payment mode (Enter to keep " + exp.getPaymentMode() + "): ");
            String modeInput = sc.nextLine().trim();
            String mode = modeInput.isEmpty() ? exp.getPaymentMode() : modeInput;
            System.out.print("New vendor (Enter to keep \"" + exp.getVendor() + "\"): ");
            String vendorInput = sc.nextLine().trim();
            String vendor = vendorInput.isEmpty() ? exp.getVendor() : vendorInput;
            updated = new Expense(exp.getId(), amount, category, date, desc, mode, vendor);
        }

        transactionManager.replaceTransaction(updated);
        budgetManager.syncExpensesFromTransactions(transactionManager.getAllTransactions());
        System.out.println("Updated -> " + updated);
    }

    private static void deleteTransactionFlow(BudgetManager budgetManager,
                                              TransactionManager transactionManager) {
        List<Transaction> all = transactionManager.getAllTransactions();
        printTransactions(all);
        if (all.isEmpty()) return;

        String id = readText("Enter Transaction ID to delete: ");
        boolean removed = transactionManager.deleteTransaction(id);
        if (removed) {
            budgetManager.syncExpensesFromTransactions(transactionManager.getAllTransactions());
            System.out.println("Deleted transaction: " + id);
        } else {
            System.out.println("Transaction not found: " + id);
        }
    }

    private static void addCategoryFlow(CategoryManager categoryManager) {
        int id = readPositiveId("Enter Category ID: ");
        String name = readText("Enter Category Name: ");
        System.out.print("Enter Category Type (INCOME/EXPENSE, default EXPENSE): ");
        String typeRaw = sc.nextLine().trim();
        String type = typeRaw.isEmpty() ? "EXPENSE" : InputValidator.parseTransactionType(typeRaw).name();
        categoryManager.addCategory(new Category(id, name, type));
    }

    private static void deleteCategoryFlow(CategoryManager categoryManager,
                                           BudgetManager budgetManager,
                                           TransactionManager transactionManager) {
        int deleteId = readPositiveId("Enter Category ID to delete: ");
        Category cat = categoryManager.getCategoryById(deleteId);
        if (cat == null) {
            System.out.println("Category not found!");
            return;
        }
        if (cat.isBuiltIn()) {
            System.out.println("Built-in default categories cannot be deleted.");
            return;
        }
        String categoryName = cat.getCategoryName();
        if (budgetManager.hasBudgetForCategory(categoryName)) {
            System.out.println("Cannot delete category! This category has an existing budget.");
            return;
        }
        if (!transactionManager.getByCategory(categoryName).isEmpty()) {
            System.out.println("Cannot delete category! This category has existing transactions.");
            return;
        }
        categoryManager.deleteCategory(deleteId);
    }

    private static void addBudgetFlow(CategoryManager categoryManager,
                                      BudgetManager budgetManager,
                                      TransactionManager transactionManager) {
        String category = readText("Enter Category: ");
        InputValidator.validateCategoryExists(category, categoryManager.categoryExists(category));
        double budgetAmount = readPositiveAmount("Enter Monthly Budget: ");
        String month = readMonth("Enter Month (YYYY-MM): ").toString();

        Budget budget = new Budget(category, budgetAmount, month);
        budgetManager.addBudget(budget);
        budgetManager.syncExpensesFromTransactions(transactionManager.getAllTransactions());
    }

    private static void printTransactions(List<Transaction> list) {
        if (list.isEmpty()) {
            System.out.println("No transactions found.");
            return;
        }
        System.out.println("\n--- Transactions (" + list.size() + ") ---");
        for (Transaction t : list) {
            System.out.println(t);
        }
    }
}
