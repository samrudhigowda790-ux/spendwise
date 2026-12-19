
import java.util.Scanner;

public class AnalyticsManager {

    public static void main(String[] args) {

        Scanner sc = new Scanner(System.in);

        System.out.println("===== PERSONAL EXPENSE TRACKER =====");

        System.out.print("Enter monthly income: ");
        double income = sc.nextDouble();

        System.out.print("Enter food expenses: ");
        double food = sc.nextDouble();

        System.out.print("Enter travel expenses: ");
        double travel = sc.nextDouble();

        System.out.print("Enter shopping expenses: ");
        double shopping = sc.nextDouble();

        System.out.print("Enter entertainment expenses: ");
        double entertainment = sc.nextDouble();

        double totalExpense = food + travel + shopping + entertainment;
        double savings = income - totalExpense;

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

            System.out.println("Food: " + food / totalExpense * 100 + "%");
            System.out.println("Travel: " + travel / totalExpense * 100 + "%");
            System.out.println("Shopping: " + shopping / totalExpense * 100 + "%");
            System.out.println("Entertainment: " + entertainment / totalExpense * 100 + "%");
        }

        System.out.println("\n===== FINANCIAL STATUS =====");

        if (savings > 0) {
            System.out.println("You have savings this month.");
        } else if (savings == 0) {
            System.out.println("Your income equals your expenses.");
        } else {
            System.out.println("Warning: You spent more than your income.");
        }

        sc.close();
    }
}
