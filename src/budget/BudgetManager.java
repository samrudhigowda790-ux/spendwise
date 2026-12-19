package budget;

import persistence.BudgetRecord;
import persistence.SpendWiseRepository;
import transaction.Transaction;
import transaction.TransactionType;

import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class BudgetManager {

    private final ArrayList<Budget> budgets;
    private SpendWiseRepository repository;

    public BudgetManager() {
        budgets = new ArrayList<>();
    }

    public void setRepository(SpendWiseRepository repository) {
        this.repository = repository;
    }

    public void loadFromRepository() {
        if (repository == null) return;
        budgets.clear();
        for (BudgetRecord rec : repository.loadBudgets()) {
            budgets.add(new Budget(rec.getCategoryName(), rec.getBudgetAmount(), rec.getMonth()));
        }
    }

    /**
     * Recalculates totalExpense for every budget from actual stored EXPENSE transactions.
     */
    public void syncExpensesFromTransactions(List<Transaction> transactions) {
        for (Budget b : budgets) {
            b.setTotalExpense(0.0);
        }
        if (transactions == null) return;

        for (Transaction t : transactions) {
            if (t.getType() != TransactionType.EXPENSE) continue;
            String txMonth = YearMonth.from(t.getDate()).toString();
            for (Budget b : budgets) {
                if (b.getCategoryName().equalsIgnoreCase(t.getCategory())
                        && b.getMonth().equalsIgnoreCase(txMonth)) {
                    b.addExpense(t.getAmount());
                }
            }
        }
    }

    // Add a new category budget
    public void addBudget(Budget budget) {
        if (budget == null) {
            System.out.println("Budget cannot be null!");
            return;
        }
        for (Budget b : budgets) {
            if (b.getCategoryName().equalsIgnoreCase(budget.getCategoryName())
                    && b.getMonth().equalsIgnoreCase(budget.getMonth())) {
                System.out.println("Budget already exists!");
                return;
            }
        }
        if (repository != null) {
            repository.saveBudget(new BudgetRecord(
                    budget.getCategoryName(), budget.getMonth(), budget.getBudgetAmount()));
        }
        budgets.add(budget);
        System.out.println("Budget added successfully!");
    }

    // Add expense to a category
    public void addExpense(String categoryName, String month, double amount) {
        if (amount <= 0) {
            System.out.println("Invalid expense! Enter an amount greater than zero.");
            return;
        }
        for (Budget b : budgets) {
            if (b.getCategoryName().equalsIgnoreCase(categoryName)
                    && b.getMonth().equalsIgnoreCase(month)) {
                b.addExpense(amount);
                System.out.println("Expense recorded against budget!");
                b.displayBudget();
                return;
            }
        }
        System.out.println("No budget found for this category and month!");
    }

    // Display all budgets
    public void displayAllBudgets() {
        if (budgets.isEmpty()) {
            System.out.println("No budgets available!");
            return;
        }
        for (Budget b : budgets) {
            b.displayBudget();
            System.out.println("----------------------");
        }
    }

    // Edit an existing category budget
    public void editBudget(String categoryName, String month, double newAmount) {
        for (Budget b : budgets) {
            if (b.getCategoryName().equalsIgnoreCase(categoryName)
                    && b.getMonth().equalsIgnoreCase(month)) {
                if (newAmount <= 0) {
                    System.out.println("Invalid budget amount!");
                    return;
                }
                b.setBudgetAmount(newAmount);
                if (repository != null) {
                    repository.updateBudget(b.getCategoryName(), b.getMonth(), newAmount);
                }
                System.out.println("Budget updated successfully!");
                return;
            }
        }
        System.out.println("Budget not found!");
    }

    // Delete an existing category budget
    public void deleteBudget(String categoryName, String month) {
        for (Budget b : budgets) {
            if (b.getCategoryName().equalsIgnoreCase(categoryName)
                    && b.getMonth().equalsIgnoreCase(month)) {
                if (repository != null) {
                    repository.deleteBudget(b.getCategoryName(), b.getMonth());
                }
                budgets.remove(b);
                System.out.println("Budget deleted successfully!");
                return;
            }
        }
        System.out.println("Budget not found!");
    }

    public void displayMonthlyBudgets(String month) {
        boolean found = false;
        System.out.println("\n===== " + month + " BUDGET REPORT =====");
        for (Budget b : budgets) {
            if (b.getMonth().equalsIgnoreCase(month)) {
                found = true;
                System.out.println("\nCategory: " + b.getCategoryName());
                System.out.println("Budget: Rs. " + b.getBudgetAmount());
                System.out.println("Spent: Rs. " + b.getTotalExpense());
                double remaining = b.getBudgetAmount() - b.getTotalExpense();
                if (remaining < 0) {
                    System.out.println("WARNING: Budget exceeded by Rs. "
                            + String.format("%.2f", Math.abs(remaining)));
                } else {
                    System.out.println("Remaining Budget: Rs. " + String.format("%.2f", remaining));
                }
            }
        }
        if (!found) {
            System.out.println("No budgets found for this month!");
        }
    }

    public void viewCategoryExpense(String categoryName, String month) {
        for (Budget b : budgets) {
            if (b.getCategoryName().equalsIgnoreCase(categoryName)
                    && b.getMonth().equalsIgnoreCase(month)) {
                System.out.println("\n--- Expense Details ---");
                System.out.println("Category: " + b.getCategoryName());
                System.out.println("Month: " + b.getMonth());
                System.out.println("Total Expense: Rs. " + b.getTotalExpense());
                System.out.println("Monthly Budget: Rs. " + b.getBudgetAmount());
                System.out.println("Remaining Budget: Rs. " + b.getRemainingBudget());
                return;
            }
        }
        System.out.println("No records found!");
    }

    public void displayMonthlyExpenseSummary(String month) {
        double total = 0;
        System.out.println("\n--- Monthly Budgeted Expense Summary ---");
        System.out.println("Month: " + month);
        boolean found = false;
        for (Budget b : budgets) {
            if (b.getMonth().equalsIgnoreCase(month)) {
                System.out.println(b.getCategoryName() + ": Rs. " + b.getTotalExpense());
                total += b.getTotalExpense();
                found = true;
            }
        }
        if (found) {
            System.out.println("-------------------------");
            System.out.println("Total Monthly Budgeted Expense: Rs. " + total);
        } else {
            System.out.println("No records found for this month!");
        }
    }

    public void displayTotalBudget(String month) {
        double totalBudget = 0;
        double totalExpense = 0;
        boolean found = false;
        System.out.println("\n--- Total Budget Summary ---");
        System.out.println("Month: " + month);
        for (Budget b : budgets) {
            if (b.getMonth().equalsIgnoreCase(month)) {
                totalBudget += b.getBudgetAmount();
                totalExpense += b.getTotalExpense();
                found = true;
            }
        }
        if (!found) {
            System.out.println("No budget records found!");
            return;
        }
        System.out.println("Total Budget: Rs. " + totalBudget);
        System.out.println("Total Expense: Rs. " + totalExpense);
        System.out.println("Remaining Amount: Rs. " + (totalBudget - totalExpense));
    }

    public void displayBudgetPercentage(String month) {
        boolean found = false;
        System.out.println("\n--- Budget Usage Report ---");
        for (Budget b : budgets) {
            if (b.getMonth().equalsIgnoreCase(month)) {
                found = true;
                double budget = b.getBudgetAmount();
                double expense = b.getTotalExpense();
                double percentage = (budget > 0) ? (expense / budget) * 100.0 : 0.0;
                System.out.println("\nCategory: " + b.getCategoryName());
                System.out.printf("Budget Used: %.2f%%\n", percentage);
                if (percentage > 100.0) {
                    System.out.println("WARNING: Budget exceeded!");
                }
            }
        }
        if (!found) {
            System.out.println("No budget records found!");
        }
    }

    public void findHighestExpenseCategory(String month) {
        Budget highest = null;
        for (Budget b : budgets) {
            if (b.getMonth().equalsIgnoreCase(month)) {
                if (highest == null || b.getTotalExpense() > highest.getTotalExpense()) {
                    highest = b;
                }
            }
        }
        if (highest == null) {
            System.out.println("No records found for this month!");
        } else {
            System.out.println("\n--- Highest Expense Category ---");
            System.out.println("Category: " + highest.getCategoryName());
            System.out.println("Expense: Rs. " + highest.getTotalExpense());
        }
    }

    public boolean hasBudgetForCategory(String categoryName) {
        for (Budget b : budgets) {
            if (b.getCategoryName().equalsIgnoreCase(categoryName)) {
                return true;
            }
        }
        return false;
    }

    public Budget getBudget(String categoryName, String month) {
        for (Budget b : budgets) {
            if (b.getCategoryName().equalsIgnoreCase(categoryName)
                    && b.getMonth().equalsIgnoreCase(month)) {
                return b;
            }
        }
        return null;
    }

    public List<Budget> getBudgets() {
        return Collections.unmodifiableList(budgets);
    }
}
