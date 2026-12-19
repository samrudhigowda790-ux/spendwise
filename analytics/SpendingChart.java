package analytics;

import java.util.Map;
import java.util.Scanner;

public class SpendingChart {

    public static void displayChart(Map<String, Double> categoryTotals) {
        System.out.println("\n===== SPENDING CHART (1 * = Rs. 500) =====");
        if (categoryTotals == null || categoryTotals.isEmpty()) {
            System.out.println("No spending data to chart.");
            return;
        }
        for (Map.Entry<String, Double> entry : categoryTotals.entrySet()) {
            System.out.printf("%-15s : ", entry.getKey());
            int bars = (int) Math.ceil(entry.getValue() / 500.0);
            for (int j = 0; j < bars; j++) {
                System.out.print("*");
            }
            System.out.printf(" Rs. %.2f%n", entry.getValue());
        }
    }

    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);

        double food = SavingsCalculator.readNonNegativeDouble(sc, "Enter Food expenses: ");
        double travel = SavingsCalculator.readNonNegativeDouble(sc, "Enter Travel expenses: ");
        double shopping = SavingsCalculator.readNonNegativeDouble(sc, "Enter Shopping expenses: ");
        double entertainment = SavingsCalculator.readNonNegativeDouble(sc, "Enter Entertainment expenses: ");

        double[] expenses = {food, travel, shopping, entertainment};
        String[] categories = {"Food", "Travel", "Shopping", "Entertainment"};

        System.out.println("\n===== SPENDING CHART =====");
        for (int i = 0; i < expenses.length; i++) {
            System.out.print(categories[i] + ": ");
            int bars = (int) Math.ceil(expenses[i] / 500.0);
            for (int j = 0; j < bars; j++) {
                System.out.print("*");
            }
            System.out.println(" Rs. " + expenses[i]);
        }

        sc.close();
    }
}
