package analytics;

import transaction.Transaction;

import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

public class MonthlySummary {

    public static List<Transaction> filterByMonth(List<Transaction> transactions, YearMonth month) {
        List<Transaction> filtered = new ArrayList<>();
        if (transactions == null || month == null) return filtered;
        for (Transaction t : transactions) {
            if (YearMonth.from(t.getDate()).equals(month)) {
                filtered.add(t);
            }
        }
        return filtered;
    }

    public static void displayMonthlySummary(List<Transaction> transactions, YearMonth month) {
        List<Transaction> monthly = filterByMonth(transactions, month);
        double totalIncome = SavingsCalculator.calculateTotalIncome(monthly);
        double totalExpense = SavingsCalculator.calculateTotalExpense(monthly);
        double savings = SavingsCalculator.calculateSavings(totalIncome, totalExpense);

        System.out.println("\n===== MONTHLY FINANCIAL SUMMARY (" + month + ") =====");
        System.out.println("Transactions Count: " + monthly.size());
        System.out.printf("Total Income:   Rs. %.2f%n", totalIncome);
        System.out.printf("Total Expenses: Rs. %.2f%n", totalExpense);
        System.out.printf("Net Savings:    Rs. %.2f%n", savings);
        System.out.println("Status: " + SavingsCalculator.getFinancialStatusMessage(savings));
    }

    public static void displayOverallSummary(List<Transaction> transactions) {
        double totalIncome = SavingsCalculator.calculateTotalIncome(transactions);
        double totalExpense = SavingsCalculator.calculateTotalExpense(transactions);
        double savings = SavingsCalculator.calculateSavings(totalIncome, totalExpense);

        System.out.println("\n===== OVERALL FINANCIAL SUMMARY =====");
        System.out.println("Total Transactions: " + (transactions == null ? 0 : transactions.size()));
        System.out.printf("Total Income:   Rs. %.2f%n", totalIncome);
        System.out.printf("Total Expenses: Rs. %.2f%n", totalExpense);
        System.out.printf("Net Balance:    Rs. %.2f%n", savings);
        System.out.println("Status: " + SavingsCalculator.getFinancialStatusMessage(savings));
    }

    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        System.out.println("===== MONTHLY SUMMARY =====");

        double totalIncome = SavingsCalculator.readNonNegativeDouble(sc, "Enter total income: ");
        double totalExpense = SavingsCalculator.readNonNegativeDouble(sc, "Enter total expenses: ");
        double savings = SavingsCalculator.calculateSavings(totalIncome, totalExpense);

        System.out.println("\n===== REPORT =====");
        System.out.println("Total Income: Rs. " + totalIncome);
        System.out.println("Total Expenses: Rs. " + totalExpense);
        System.out.println("Total Savings: Rs. " + savings);
        System.out.println("Status: " + SavingsCalculator.getFinancialStatusMessage(savings));

        sc.close();
    }
}
