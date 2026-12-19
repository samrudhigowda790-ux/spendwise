
import java.util.Scanner;

public class MonthlySummary {

    public static void main(String[] args) {

        Scanner sc = new Scanner(System.in);

        double totalIncome = 0;
        double totalExpense = 0;

        System.out.println("===== MONTHLY SUMMARY =====");

        System.out.print("Enter total income: ");
        totalIncome = sc.nextDouble();

        System.out.print("Enter total expenses: ");
        totalExpense = sc.nextDouble();

        double savings = totalIncome - totalExpense;

        System.out.println("\n===== REPORT =====");
        System.out.println("Total Income: Rs. " + totalIncome);
        System.out.println("Total Expenses: Rs. " + totalExpense);
        System.out.println("Total Savings: Rs. " + savings);

        if (savings > 0) {
            System.out.println("Status: You have savings.");
        } else if (savings == 0) {
            System.out.println("Status: Income and expenses are equal.");
        } else {
            System.out.println("Status: Expenses exceed income.");
        }

        sc.close();
    }
}
