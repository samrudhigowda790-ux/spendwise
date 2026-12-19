package budget;

import validation.InputValidator;

public class Budget {

    private String categoryName;
    private double budgetAmount;
    private String month;
    private double totalExpense;

    public Budget(String categoryName, double budgetAmount, String month) {
        this.categoryName = InputValidator.validateRequiredText(categoryName, "Category");
        this.budgetAmount = InputValidator.validatePositiveAmount(budgetAmount, "Budget amount");
        this.month = InputValidator.validateMonthString(month);
        this.totalExpense = 0;
    }

    public String getCategoryName() {
        return categoryName;
    }

    public double getBudgetAmount() {
        return budgetAmount;
    }

    public String getMonth() {
        return month;
    }

    public double getTotalExpense() {
        return totalExpense;
    }

    public void setTotalExpense(double totalExpense) {
        this.totalExpense = Math.max(0.0, Math.round(totalExpense * 100.0) / 100.0);
    }

    public void addExpense(double amount) {
        double valid = InputValidator.validatePositiveAmount(amount, "Expense amount");
        totalExpense = Math.round((totalExpense + valid) * 100.0) / 100.0;
    }

    public void displayBudget() {
        System.out.println("Category: " + categoryName);
        System.out.println("Month: " + month);
        System.out.println("Budget: Rs. " + budgetAmount);
        System.out.println("Total Expense: Rs. " + totalExpense);
        System.out.println("Remaining Budget: Rs. " + getRemainingBudget());

        if (totalExpense > budgetAmount) {
            System.out.println("WARNING: Budget exceeded by Rs. "
                    + String.format("%.2f", totalExpense - budgetAmount) + "!");
        } else if (totalExpense == budgetAmount) {
            System.out.println("ALERT: You have reached your budget!");
        } else {
            System.out.println("You are within your budget.");
        }
    }

    public void setBudgetAmount(double budgetAmount) {
        this.budgetAmount = InputValidator.validatePositiveAmount(budgetAmount, "Budget amount");
    }

    public double getRemainingBudget() {
        return Math.round((budgetAmount - totalExpense) * 100.0) / 100.0;
    }
}
