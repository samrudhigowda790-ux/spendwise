package transaction;

import java.time.LocalDate;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;

/**
 * Abstract base class for all personal finance transactions.
 * Shared contract used by Category/Budget, Analytics, and Persistence modules.
 */
public abstract class Transaction {
    private final String id;
    private double amount;
    private String category;
    private LocalDate date;
    private String description;

    // Constructor for brand-new transactions (auto-generates a unique ID)
    protected Transaction(double amount, String category, LocalDate date, String description) {
        this(generateId(), amount, category, date, description);
    }

    // Constructor for edits or database restoration (preserves an existing ID)
    protected Transaction(String id, double amount, String category, LocalDate date, String description) {
        if (id == null || id.trim().isEmpty()) {
            throw new IllegalArgumentException("Transaction ID cannot be empty.");
        }
        this.id = id.trim();
        setAmount(amount);
        setCategory(category);
        setDate(date);
        setDescription(description);
    }

    private static String generateId() {
        return "TXN-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase(Locale.ROOT);
    }

    protected static double round2(double value) {
        return Math.round(value * 100.0) / 100.0;
    }

    // --- Abstract contract implemented by Income and Expense ---
    public abstract TransactionType getType();

    /**
     * Positive value for income, negative value for expense.
     * Useful for net balance / savings calculations during integration.
     */
    public abstract double getSignedAmount();

    /**
     * Formatted subclass-specific metadata (source/recurring or paymentMode/vendor).
     */
    public abstract String getExtraDetail();

    // --- Getters & guarded setters ---
    public String getId() {
        return id;
    }

    public double getAmount() {
        return amount;
    }

    public void setAmount(double amount) {
        if (!Double.isFinite(amount)) {
            throw new IllegalArgumentException("Amount must be a valid number.");
        }
        double rounded = round2(amount);
        if (rounded <= 0.0) {
            throw new IllegalArgumentException("Amount must be greater than zero.");
        }
        this.amount = rounded;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        if (category == null || category.trim().isEmpty()) {
            throw new IllegalArgumentException("Category cannot be empty.");
        }
        this.category = category.trim();
    }

    public LocalDate getDate() {
        return date;
    }

    public void setDate(LocalDate date) {
        if (date == null) {
            throw new IllegalArgumentException("Date cannot be null.");
        }
        this.date = date;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = (description == null) ? "" : description.trim();
    }

    @Override
    public String toString() {
        String note = description.isEmpty() ? "-" : description;
        return String.format(Locale.ROOT,
                "[%s] %-7s | %s | %-12s | Rs. %10.2f | %s | %s",
                id, getType(), date, category, amount, note, getExtraDetail());
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Transaction)) return false;
        Transaction that = (Transaction) o;
        return id.equalsIgnoreCase(that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id.toLowerCase(Locale.ROOT));
    }
}