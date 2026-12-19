
import java.util.Scanner;

public class Main {

    static Scanner sc = new Scanner(System.in);

    // Read a valid positive number
    public static double readPositiveAmount(String message) {

        while (true) {

            System.out.print(message);

            if (sc.hasNextDouble()) {

                double amount = sc.nextDouble();
                sc.nextLine();

                if (amount > 0) {
                    return amount;
                }

                System.out.println("Amount must be greater than zero!");

            } else {

                System.out.println("Please enter a valid number!");
                sc.nextLine();
            }
        }
    }

    // Read non-empty text
    public static String readText(String message) {

        while (true) {

            System.out.print(message);
            String value = sc.nextLine().trim();

            if (!value.isEmpty()) {
                return value;
            }

            System.out.println("This field cannot be empty!");
        }
    }

    // Read a valid menu choice
    public static int readChoice() {

        while (true) {

            System.out.print("Enter your choice: ");

            if (sc.hasNextInt()) {

            int choice = sc.nextInt();
            sc.nextLine();

                return choice;

            } else {

                System.out.println("Enter a valid number!");
                sc.nextLine();
            }
        }
    }

    public static void main(String[] args) {

        BudgetManager manager = new BudgetManager();
        CategoryManager categoryManager = new CategoryManager();

        int choice;

        do {

            System.out.println("\n===== PERSONAL EXPENSE TRACKER =====");
            System.out.println("1. Add Category Budget");
            System.out.println("2. Add Expense");
            System.out.println("3. View All Budgets");
            System.out.println("4. Edit Budget");
            System.out.println("5. Delete Budget");
            System.out.println("6. Exit");
            System.out.println("7. Veiw Monthly Budget Report");
            System.out.println("8. Add Category");
            System.out.println("9. View Categories");
            System.out.println("10. Delete Category");
            System.out.println("11. View Category Expense");
            System.out.println("12. Monthly Expense Summary");
            System.out.println("13. Total Budget Summary");
            System.out.println("14. Budget Usage Percentage");
            System.out.println("15. Highest Expense Category");
            
            choice = readChoice();

            switch (choice) {

                case 1:
                    String category = readText("Enter Category: ");

                    if (!categoryManager.categoryExists(category)) {
                      System.out.println("Category does not exist!");
                      System.out.println("Please add the category first.");
                      break;
                    }

                    double budgetAmount =
                        readPositiveAmount("Enter Monthly Budget: ");

                    String month = readText("Enter Month: ");

                    Budget budget =
                        new Budget(category, budgetAmount, month);

                    manager.addBudget(budget);

                    break;

                    

                case 2:

                    String expenseCategory =
                            readText("Enter Category: ");

                    String expenseMonth =
                            readText("Enter Month: ");

                    double expense =
                            readPositiveAmount("Enter Expense: ");

                    manager.addExpense(
                            expenseCategory, expenseMonth, expense);

                    break;

                case 3:

                    manager.displayAllBudgets();
                    break;

                case 4:

                    String editCategory =
                            readText("Enter Category: ");

                    String editMonth =
                            readText("Enter Month: ");

                    double newAmount =
                            readPositiveAmount("Enter New Budget: ");

                    manager.editBudget(
                            editCategory, editMonth, newAmount);

                    break;

                case 5:

                    String deleteCategory =
                            readText("Enter Category: ");

                    String deleteMonth =
                            readText("Enter Month: ");

                    manager.deleteBudget(
                            deleteCategory, deleteMonth);

                    break;

                case 6:

                    System.out.println("Thank you for using the tracker!");
                    break;
                
                case 7:

                    String reportMonth = readText("Enter Month: ");

                    manager.displayMonthlyBudgets(reportMonth);

                    break;


                case 8:

                    System.out.print("Enter Category ID: ");
                    int id = sc.nextInt();
                    sc.nextLine();

                    String categoryName = readText("Enter Category Name: ");

                    Category newCategory = new Category(id, categoryName);

                    categoryManager.addCategory(newCategory);

                    break;


                case 9:

                    categoryManager.viewCategories();

                    break;


                case 10: {

                    System.out.print("Enter Category ID to delete: ");
                    int deleteId = readChoice();

                    if (!categoryManager.categoryExistsById(deleteId)) {

                      System.out.println("Category not found!");

                    } else {

                        String deleteCategoryName = categoryManager.getCategoryNameById(deleteId);

                        if (manager.hasBudgetForCategory(deleteCategoryName)) {

                           System.out.println("Cannot delete category!");
                           System.out.println("This category has an existing budget.");

                        } else {

                            categoryManager.deleteCategory(deleteId);
                            System.out.println("Category deleted successfully!");
        }
    }

                break;
}

                

                
                
                case 11:

                    String searchCategory = readText("Enter Category: ");

                    String searchMonth = readText("Enter Month: ");

                    manager.viewCategoryExpense(searchCategory, searchMonth);

                    break;

                case 12:

                    String summaryMonth = readText("Enter Month: ");

                    manager.displayMonthlyExpenseSummary(summaryMonth);

                    break;

                case 13:

                    String budgetMonth = readText("Enter Month: ");

                    manager.displayTotalBudget(budgetMonth);

                    break;

                case 14:

                    String percentageMonth = readText("Enter Month: ");

                    manager.displayBudgetPercentage(percentageMonth);

                    break;

                case 15:

                    String highestMonth = readText("Enter Month: ");

                    manager.findHighestExpenseCategory(highestMonth);

                    break;


                default:

                    System.out.println("Invalid menu choice!");
            }

        } while (choice != 6);

        sc.close();
    }
}
