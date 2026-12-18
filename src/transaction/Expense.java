package transaction;

import java.time.LocalDate;

/**
 * Represents money spent (food, rent, travel, bills, etc.).
 */
public class Expense extends Transaction {
    private String paymentMode;
    private String vendor;

    // Minimal convenience constructor
    public Expense(double amount, String category, LocalDate date, String description) {
        this(amount, category, date, description, "Unspecified", "");
    }

    // Full constructor for new expense entries
    public Expense(double amount, String category, LocalDate date, String description,
                   String paymentMode, String vendor) {
        super(amount, category, date, description);
        setPaymentMode(paymentMode);
        setVendor(vendor);
    }

    // Full constructor for editing or loading from database
    public Expense(String id, double amount, String category, LocalDate date, String description,
                   String paymentMode, String vendor) {
        super(id, amount, category, date, description);
        setPaymentMode(paymentMode);
        setVendor(vendor);
    }

    @Override
    public TransactionType getType() {
        return TransactionType.EXPENSE;
    }

    @Override
    public double getSignedAmount() {
        return -getAmount();
    }

    @Override
    public String getExtraDetail() {
        return "Mode: " + paymentMode + (vendor.isEmpty() ? "" : " | Vendor: " + vendor);
    }

    public String getPaymentMode() {
        return paymentMode;
    }

    public void setPaymentMode(String paymentMode) {
        this.paymentMode = (paymentMode == null || paymentMode.trim().isEmpty())
                ? "Unspecified" : paymentMode.trim();
    }

    public String getVendor() {
        return vendor;
    }

    public void setVendor(String vendor) {
        this.vendor = (vendor == null) ? "" : vendor.trim();
    }
}