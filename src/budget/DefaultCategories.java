package budget;

import java.util.List;

/**
 * Defines SpendWise's built-in Income and Expense categories so users can
 * record transactions immediately without manual category setup.
 */
public final class DefaultCategories {

    public static final List<String> INCOME_CATEGORIES = List.of(
            "General",
            "Salary",
            "Freelance",
            "Business",
            "Investments",
            "Other Income"
    );

    public static final List<String> EXPENSE_CATEGORIES = List.of(
            "General",
            "Food & Dining",
            "Shopping",
            "Transport",
            "Bills & Utilities",
            "Education",
            "Entertainment",
            "Health",
            "Other Expense"
    );

    private DefaultCategories() {
    }

    public static boolean isBuiltIn(String name, String type) {
        if (name == null || type == null) return false;
        String trimmed = name.trim();
        if ("INCOME".equalsIgnoreCase(type.trim())) {
            return INCOME_CATEGORIES.stream().anyMatch(c -> c.equalsIgnoreCase(trimmed));
        }
        if ("EXPENSE".equalsIgnoreCase(type.trim())) {
            return EXPENSE_CATEGORIES.stream().anyMatch(c -> c.equalsIgnoreCase(trimmed));
        }
        return false;
    }
}
