
import java.util.Scanner;

public class SpendingChart {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);

        System.out.print("Enter Food expenses: ");
        double food = sc.nextDouble();

        System.out.print("Enter Travel expenses: ");
        double travel = sc.nextDouble();

        System.out.print("Enter Shopping expenses: ");
        double shopping = sc.nextDouble();

        System.out.print("Enter Entertainment expenses: ");
        double entertainment = sc.nextDouble();

        double[] expenses = {food, travel, shopping, entertainment};
        String[] categories = {
            "Food", "Travel", "Shopping", "Entertainment"
        };

        System.out.println("\n===== SPENDING CHART =====");

        for (int i = 0; i < expenses.length; i++) {
            System.out.print(categories[i] + ": ");

            int bars = (int)Math.ceil(expenses[i] / 500.0);

            for (int j = 0; j < bars; j++) {
                System.out.print("*");
            }

            System.out.println(" Rs. " + expenses[i]);
        }

        sc.close();
    }
}
