package analytics;

import transaction.Transaction;
import transaction.TransactionType;

import java.time.YearMonth;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Scanner;

public class CategoryAnalysis {

    public static Map<String, Double> calculateCategoryTotals(List<Transaction> transactions, TransactionType type) {
        Map<String, Double> totals = new LinkedHashMap<>();
        if (transactions == null || type == null) return totals;

        for (Transaction t : transactions) {
            if (t.getType() == type) {
                String key = t.getCategory();
                totals.put(key, Math.round((totals.getOrDefault(key, 0.0) + t.getAmount()) * 100.0) / 100.0);
            }
        }
        return totals;
    }

    public static void displayCategoryAnalysis(List<Transaction> transactions, YearMonth month) {
        List<Transaction> monthly = MonthlySummary.filterByMonth(transactions, month);
        Map<String, Double> expenseByCategory = calculateCategoryTotals(monthly, TransactionType.EXPENSE);

        System.out.println("\n===== CATEGORY-WISE EXPENSE ANALYSIS (" + month + ") =====");
        if (expenseByCategory.isEmpty()) {
            System.out.println("No expenses recorded for " + month + ".");
            return;
        }

        double totalExpense = 0.0;
        for (double val : expenseByCategory.values()) {
            totalExpense += val;
        }

        for (Map.Entry<String, Double> entry : expenseByCategory.entrySet()) {
            double pct = (totalExpense > 0) ? (entry.getValue() / totalExpense) * 100.0 : 0.0;
            System.out.printf("%-15s : Rs. %10.2f (%.2f%%)%n", entry.getKey(), entry.getValue(), pct);
        }
        System.out.printf("Total Expenses  : Rs. %10.2f%n", totalExpense);
    }

    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        System.out.println("===== CATEGORY-WISE EXPENSE ANALYSIS =====");

        double food = SavingsCalculator.readNonNegativeDouble(sc, "Enter Food expenses: ");
        double travel = SavingsCalculator.readNonNegativeDouble(sc, "Enter Travel expenses: ");
        double shopping = SavingsCalculator.readNonNegativeDouble(sc, "Enter Shopping expenses: ");
        double entertainment = SavingsCalculator.readNonNegativeDouble(sc, "Enter Entertainment expenses: ");

        double total = food + travel + shopping + entertainment;

        System.out.println("\n===== SPENDING REPORT =====");
        System.out.println("Food: Rs. " + food);
        System.out.println("Travel: Rs. " + travel);
        System.out.println("Shopping: Rs. " + shopping);
        System.out.println("Entertainment: Rs. " + entertainment);
        System.out.println("Total Expenses: Rs. " + total);

        if (total > 0) {
            System.out.println("\nSPENDING PERCENTAGE");
            System.out.printf("Food: %.2f%%%n", (food / total * 100));
            System.out.printf("Travel: %.2f%%%n", (travel / total * 100));
            System.out.printf("Shopping: %.2f%%%n", (shopping / total * 100));
            System.out.printf("Entertainment: %.2f%%%n", (entertainment / total * 100));
        }

        sc.close();
    }
}
