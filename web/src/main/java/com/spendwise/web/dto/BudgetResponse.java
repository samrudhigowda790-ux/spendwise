package com.spendwise.web.dto;

import budget.Budget;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

public class BudgetResponse {
    private String id;
    private String category;
    private String month;
    private double budgetAmount;
    private double spentAmount;
    private double remainingAmount;
    private double usagePercentage;
    private String status;

    public static String encodeId(String category, String month) {
        String raw = category + "\n" + month;
        return Base64.getUrlEncoder().withoutPadding().encodeToString(raw.getBytes(StandardCharsets.UTF_8));
    }

    public static String[] decodeId(String id) {
        try {
            String raw = new String(Base64.getUrlDecoder().decode(id), StandardCharsets.UTF_8);
            String[] parts = raw.split("\n", 2);
            if (parts.length != 2) {
                throw new IllegalArgumentException("Invalid budget ID format.");
            }
            return parts;
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Invalid budget ID: " + id);
        }
    }

    public static BudgetResponse from(Budget b) {
        BudgetResponse dto = new BudgetResponse();
        dto.id = encodeId(b.getCategoryName(), b.getMonth());
        dto.category = b.getCategoryName();
        dto.month = b.getMonth();
        dto.budgetAmount = b.getBudgetAmount();
        dto.spentAmount = b.getTotalExpense();
        dto.remainingAmount = b.getRemainingBudget();
        double pct = (b.getBudgetAmount() > 0) ? (b.getTotalExpense() / b.getBudgetAmount()) * 100.0 : 0.0;
        dto.usagePercentage = Math.round(pct * 100.0) / 100.0;
        if (b.getTotalExpense() > b.getBudgetAmount()) {
            dto.status = "EXCEEDED";
        } else if (dto.usagePercentage >= 80.0) {
            dto.status = "APPROACHING";
        } else {
            dto.status = "NORMAL";
        }
        return dto;
    }

    public String getId() { return id; }
    public String getCategory() { return category; }
    public String getMonth() { return month; }
    public double getBudgetAmount() { return budgetAmount; }
    public double getSpentAmount() { return spentAmount; }
    public double getRemainingAmount() { return remainingAmount; }
    public double getUsagePercentage() { return usagePercentage; }
    public String getStatus() { return status; }
}
