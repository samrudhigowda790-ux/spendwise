
import java.util.Scanner;

public class SavingsCalculator {

    public static void main(String[] args) {

        Scanner sc = new Scanner(System.in);

        System.out.println("===== SAVINGS CALCULATOR =====");

        System.out.print("Enter total income: ");
        double income = sc.nextDouble();

        System.out.print("Enter total expenses: ");
        double expenses = sc.nextDouble();

        double savings = income - expenses;

        System.out.println("\n===== SAVINGS REPORT =====");
        System.out.println("Income: Rs. " + income);
        System.out.println("Expenses: Rs. " + expenses);
        System.out.println("Savings: Rs. " + savings);

        if (savings > 0) {
            System.out.println("Status: Good! You saved money.");
        } else if (savings == 0) {
            System.out.println("Status: No savings this month.");
        } else {
            System.out.println("Status: Expenses exceeded income.");
        }

        sc.close();
    }
}
