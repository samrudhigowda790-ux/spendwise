package analytics;

import transaction.Transaction;
import transaction.TransactionType;

import java.time.YearMonth;
import java.util.List;
import java.util.Map;
import java.util.Scanner;

public class AnalyticsManager {

    public static void displayFullMonthlyReport(List<Transaction> transactions, YearMonth month) {
        MonthlySummary.displayMonthlySummary(transactions, month);
        CategoryAnalysis.displayCategoryAnalysis(transactions, month);
        List<Transaction> monthly = MonthlySummary.filterByMonth(transactions, month);
        Map<String, Double> totals = CategoryAnalysis.calculateCategoryTotals(monthly, TransactionType.EXPENSE);
        if (!totals.isEmpty()) {
            SpendingChart.displayChart(totals);
        }
    }

    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        System.out.println("===== PERSONAL EXPENSE TRACKER =====");

        double income = SavingsCalculator.readNonNegativeDouble(sc, "Enter monthly income: ");
        double food = SavingsCalculator.readNonNegativeDouble(sc, "Enter food expenses: ");
        double travel = SavingsCalculator.readNonNegativeDouble(sc, "Enter travel expenses: ");
        double shopping = SavingsCalculator.readNonNegativeDouble(sc, "Enter shopping expenses: ");
        double entertainment = SavingsCalculator.readNonNegativeDouble(sc, "Enter entertainment expenses: ");

        double totalExpense = food + travel + shopping + entertainment;
        double savings = SavingsCalculator.calculateSavings(income, totalExpense);

        System.out.println("\n===== MONTHLY ANALYTICS REPORT =====");
        System.out.println("Total Income: Rs. " + income);
        System.out.println("Total Expenses: Rs. " + totalExpense);
        System.out.println("Total Savings: Rs. " + savings);

        System.out.println("\n===== CATEGORY ANALYSIS =====");
        System.out.println("Food: Rs. " + food);
        System.out.println("Travel: Rs. " + travel);
        System.out.println("Shopping: Rs. " + shopping);
        System.out.println("Entertainment: Rs. " + entertainment);

        if (totalExpense > 0) {
            System.out.println("\n===== SPENDING PERCENTAGE =====");
            System.out.printf("Food: %.2f%%%n", food / totalExpense * 100);
            System.out.printf("Travel: %.2f%%%n", travel / totalExpense * 100);
            System.out.printf("Shopping: %.2f%%%n", shopping / totalExpense * 100);
            System.out.printf("Entertainment: %.2f%%%n", entertainment / totalExpense * 100);
        }

        System.out.println("\n===== FINANCIAL STATUS =====");
        System.out.println(SavingsCalculator.getFinancialStatusMessage(savings));

        sc.close();
    }
}
