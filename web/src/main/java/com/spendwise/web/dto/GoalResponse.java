package com.spendwise.web.dto;

public class GoalResponse {
    private String id;
    private String name;
    private double targetAmount;
    private double currentAmount;
    private double remainingAmount;
    private double progressPercentage;
    private String targetDate;
    private String status;

    public GoalResponse(String id, String name, double targetAmount, double currentAmount, String targetDate) {
        this.id = id;
        this.name = name;
        this.targetAmount = Math.round(targetAmount * 100.0) / 100.0;
        this.currentAmount = Math.round(currentAmount * 100.0) / 100.0;
        this.remainingAmount = Math.max(0.0, Math.round((targetAmount - currentAmount) * 100.0) / 100.0);
        double pct = (targetAmount > 0) ? (currentAmount / targetAmount) * 100.0 : 0.0;
        this.progressPercentage = Math.min(100.0, Math.round(pct * 100.0) / 100.0);
        this.targetDate = targetDate;
        this.status = (currentAmount >= targetAmount) ? "COMPLETED" : "IN_PROGRESS";
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public double getTargetAmount() { return targetAmount; }
    public double getCurrentAmount() { return currentAmount; }
    public double getRemainingAmount() { return remainingAmount; }
    public double getProgressPercentage() { return progressPercentage; }
    public String getTargetDate() { return targetDate; }
    public String getStatus() { return status; }
}
