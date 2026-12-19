package com.spendwise.web.dto;

import budget.Category;

public class CategoryResponse {
    private int id;
    private String name;
    private String type;
    private boolean builtIn;
    private int transactionCount;
    private int budgetCount;
    private double totalAmount;

    public static CategoryResponse from(Category c, int transactionCount, int budgetCount, double totalAmount) {
        CategoryResponse dto = new CategoryResponse();
        dto.id = c.getCategoryId();
        dto.name = c.getCategoryName();
        dto.type = c.getCategoryType();
        dto.builtIn = c.isBuiltIn();
        dto.transactionCount = transactionCount;
        dto.budgetCount = budgetCount;
        dto.totalAmount = Math.round(totalAmount * 100.0) / 100.0;
        return dto;
    }

    public int getId() { return id; }
    public String getName() { return name; }
    public String getType() { return type; }
    public boolean isBuiltIn() { return builtIn; }
    public int getTransactionCount() { return transactionCount; }
    public int getBudgetCount() { return budgetCount; }
    public double getTotalAmount() { return totalAmount; }
}
