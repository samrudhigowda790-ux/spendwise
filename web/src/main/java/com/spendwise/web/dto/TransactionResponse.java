package com.spendwise.web.dto;

import transaction.Expense;
import transaction.Income;
import transaction.Transaction;

public class TransactionResponse {
    private String id;
    private String type;
    private double amount;
    private double signedAmount;
    private String category;
    private String date;
    private String description;
    private String source;
    private boolean recurring;
    private String paymentMode;
    private String vendor;
    private String extraDetail;

    public static TransactionResponse from(Transaction tx) {
        TransactionResponse dto = new TransactionResponse();
        dto.id = tx.getId();
        dto.type = tx.getType().name();
        dto.amount = tx.getAmount();
        dto.signedAmount = tx.getSignedAmount();
        dto.category = tx.getCategory();
        dto.date = tx.getDate().toString();
        dto.description = tx.getDescription();
        dto.extraDetail = tx.getExtraDetail();
        if (tx instanceof Income inc) {
            dto.source = inc.getSource();
            dto.recurring = inc.isRecurring();
        } else if (tx instanceof Expense exp) {
            dto.paymentMode = exp.getPaymentMode();
            dto.vendor = exp.getVendor();
        }
        return dto;
    }

    public String getId() { return id; }
    public String getType() { return type; }
    public double getAmount() { return amount; }
    public double getSignedAmount() { return signedAmount; }
    public String getCategory() { return category; }
    public String getDate() { return date; }
    public String getDescription() { return description; }
    public String getSource() { return source; }
    public boolean isRecurring() { return recurring; }
    public String getPaymentMode() { return paymentMode; }
    public String getVendor() { return vendor; }
    public String getExtraDetail() { return extraDetail; }
}
