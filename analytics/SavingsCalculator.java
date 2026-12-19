package analytics;

import transaction.Transaction;
import transaction.TransactionType;

import java.util.List;
import java.util.Scanner;

public class SavingsCalculator {

    public static double calculateTotalIncome(List<Transaction> transactions) {
        if (transactions == null) return 0.0;
        double total = 0.0;
        for (Transaction t : transactions) {
            if (t.getType() == TransactionType.INCOME) {
                total += t.getAmount();
            }
        }
        return Math.round(total * 100.0) / 100.0;
    }

    public static double calculateTotalExpense(List<Transaction> transactions) {
        if (transactions == null) return 0.0;
        double total = 0.0;
        for (Transaction t : transactions) {
            if (t.getType() == TransactionType.EXPENSE) {
                total += t.getAmount();
            }
        }
        return Math.round(total * 100.0) / 100.0;
    }

    public static double calculateSavings(double income, double expenses) {
        return Math.round((income - expenses) * 100.0) / 100.0;
    }

    public static String getFinancialStatusMessage(double savings) {
        if (savings > 0) {
            return "Good! You have net savings of Rs. " + String.format("%.2f", savings) + ".";
        } else if (savings == 0) {
            return "Income and expenses are equal (zero net savings).";
        } else {
            return "Warning: Expenses exceeded income by Rs. " + String.format("%.2f", Math.abs(savings)) + ".";
        }
    }

    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        System.out.println("===== SAVINGS CALCULATOR =====");

        double income = readNonNegativeDouble(sc, "Enter total income: ");
        double expenses = readNonNegativeDouble(sc, "Enter total expenses: ");
        double savings = calculateSavings(income, expenses);

        System.out.println("\n===== SAVINGS REPORT =====");
        System.out.println("Income: Rs. " + income);
        System.out.println("Expenses: Rs. " + expenses);
        System.out.println("Savings: Rs. " + savings);
        System.out.println("Status: " + getFinancialStatusMessage(savings));

        sc.close();
    }

    static double readNonNegativeDouble(Scanner sc, String prompt) {
        while (true) {
            System.out.print(prompt);
            String raw = sc.nextLine().trim();
            try {
                double val = Double.parseDouble(raw);
                if (Double.isFinite(val) && val >= 0) {
                    return val;
                }
                System.out.println("Please enter a non-negative number.");
            } catch (NumberFormatException e) {
                System.out.println("Invalid number. Please try again.");
            }
        }
    }
}
