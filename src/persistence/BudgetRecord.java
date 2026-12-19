package persistence;

/**
 * Persistence DTO representing a Budget row.
 */
public class BudgetRecord {
    private final String categoryName;
    private final String month;
    private final double budgetAmount;

    public BudgetRecord(String categoryName, String month, double budgetAmount) {
        this.categoryName = categoryName;
        this.month = month;
        this.budgetAmount = budgetAmount;
    }

    public String getCategoryName() {
        return categoryName;
    }

    public String getMonth() {
        return month;
    }

    public double getBudgetAmount() {
        return budgetAmount;
    }
}
