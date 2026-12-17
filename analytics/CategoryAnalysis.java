
import java.util.Scanner;

public class CategoryAnalysis {

    public static void main(String[] args) {

        Scanner sc = new Scanner(System.in);

        System.out.println("===== CATEGORY-WISE EXPENSE ANALYSIS =====");

        System.out.print("Enter Food expenses: ");
        double food = sc.nextDouble();

        System.out.print("Enter Travel expenses: ");
        double travel = sc.nextDouble();

        System.out.print("Enter Shopping expenses: ");
        double shopping = sc.nextDouble();

        System.out.print("Enter Entertainment expenses: ");
        double entertainment = sc.nextDouble();

        double total = food + travel + shopping + entertainment;

        System.out.println("\n===== SPENDING REPORT =====");

        System.out.println("Food: Rs. " + food);
        System.out.println("Travel: Rs. " + travel);
        System.out.println("Shopping: Rs. " + shopping);
        System.out.println("Entertainment: Rs. " + entertainment);

        System.out.println("Total Expenses: Rs. " + total);

        if (total > 0) {
            System.out.println("\nSPENDING PERCENTAGE");

            System.out.println("Food: " + (food / total * 100) + "%");
            System.out.println("Travel: " + (travel / total * 100) + "%");
            System.out.println("Shopping: " + (shopping / total * 100) + "%");
            System.out.println("Entertainment: " + (entertainment / total * 100) + "%");
        }

        sc.close();
    }
}

