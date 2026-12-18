package transaction;

import java.time.LocalDate;

/**
 * Represents money received (salary, freelance, refund, dividend, etc.).
 */
public class Income extends Transaction {
    private String source;
    private boolean recurring;

    // Minimal convenience constructor
    public Income(double amount, String category, LocalDate date, String description) {
        this(amount, category, date, description, "General", false);
    }

    // Full constructor for new income entries
    public Income(double amount, String category, LocalDate date, String description,
                  String source, boolean recurring) {
        super(amount, category, date, description);
        setSource(source);
        this.recurring = recurring;
    }

    // Full constructor for editing or loading from database
    public Income(String id, double amount, String category, LocalDate date, String description,
                  String source, boolean recurring) {
        super(id, amount, category, date, description);
        setSource(source);
        this.recurring = recurring;
    }

    @Override
    public TransactionType getType() {
        return TransactionType.INCOME;
    }

    @Override
    public double getSignedAmount() {
        return getAmount();
    }

    @Override
    public String getExtraDetail() {
        return "Source: " + source + (recurring ? " (Recurring)" : "");
    }

    public String getSource() {
        return source;
    }

    public void setSource(String source) {
        this.source = (source == null || source.trim().isEmpty()) ? "General" : source.trim();
    }

    public boolean isRecurring() {
        return recurring;
    }

    public void setRecurring(boolean recurring) {
        this.recurring = recurring;
    }
}