package transaction;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Optional;
import java.util.Scanner;

/**
 * Standalone CLI test harness for Member 1 (Transaction Hierarchy).
 * Verifies add, view, filter, edit, and delete independently.
 */
public class Member1Demo {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        TransactionManager manager = new TransactionManager();

        System.out.println("=== Transaction Module Demo (Member 1) ===");

        while (true) {
            System.out.println("\n1. Add Income");
            System.out.println("2. Add Expense");
            System.out.println("3. View All Transactions");
            System.out.println("4. View by Type / Category / Month");
            System.out.println("5. Edit Transaction");
            System.out.println("6. Delete Transaction");
            System.out.println("7. Load Sample Transactions");
            System.out.println("8. Exit");
            System.out.print("Choice: ");

            String choice = sc.nextLine().trim();

            try {
                switch (choice) {
                    case "1":
                        addIncomeFlow(sc, manager);
                        break;
                    case "2":
                        addExpenseFlow(sc, manager);
                        break;
                    case "3":
                        printList(manager.getAllTransactions());
                        break;
                    case "4":
                        filterFlow(sc, manager);
                        break;
                    case "5":
                        editFlow(sc, manager);
                        break;
                    case "6":
                        deleteFlow(sc, manager);
                        break;
                    case "7":
                        loadSamples(manager);
                        break;
                    case "8":
                        System.out.println("Exiting demo.");
                        sc.close();
                        return;
                    default:
                        System.out.println("Invalid option. Choose 1-8.");
                }
            } catch (IllegalArgumentException | DateTimeParseException e) {
                System.out.println("Error: " + e.getMessage());
            }
        }
    }

    private static void addIncomeFlow(Scanner sc, TransactionManager manager) {
        double amount = readDouble(sc, "Amount: ");
        String category = readText(sc, "Category (e.g., Salary, Freelance): ");
        LocalDate date = readDate(sc, "Date (YYYY-MM-DD, Enter for today): ", true);
        String desc = readText(sc, "Description (optional): ");
        String source = readText(sc, "Source (e.g., Employer): ");
        boolean recurring = readBoolean(sc, "Recurring? (y/n): ", false);

        Transaction added = manager.addTransaction(new Income(amount, category, date, desc, source, recurring));
        System.out.println("Added -> " + added);
    }

    private static void addExpenseFlow(Scanner sc, TransactionManager manager) {
        double amount = readDouble(sc, "Amount: ");
        String category = readText(sc, "Category (e.g., Food, Rent, Travel): ");
        LocalDate date = readDate(sc, "Date (YYYY-MM-DD, Enter for today): ", true);
        String desc = readText(sc, "Description (optional): ");
        String mode = readText(sc, "Payment Mode (UPI/Card/Cash/NetBanking): ");
        String vendor = readText(sc, "Vendor (optional): ");

        Transaction added = manager.addTransaction(new Expense(amount, category, date, desc, mode, vendor));
        System.out.println("Added -> " + added);
    }

    private static void filterFlow(Scanner sc, TransactionManager manager) {
        System.out.println("Filter by: (1) Income  (2) Expense  (3) Category  (4) Month");
        System.out.print("Selection: ");
        String sub = sc.nextLine().trim();

        switch (sub) {
            case "1":
                printList(manager.getByType(TransactionType.INCOME));
                break;
            case "2":
                printList(manager.getByType(TransactionType.EXPENSE));
                break;
            case "3":
                String cat = readText(sc, "Category: ");
                printList(manager.getByCategory(cat));
                break;
            case "4":
                int year = readInt(sc, "Year (e.g., 2026): ");
                int month = readInt(sc, "Month (1-12): ");
                printList(manager.getByMonth(year, month));
                break;
            default:
                System.out.println("Invalid filter option.");
        }
    }

    private static void editFlow(Scanner sc, TransactionManager manager) {
        printList(manager.getAllTransactions());
        if (manager.isEmpty()) return;

        String id = readText(sc, "Enter Transaction ID to edit: ");
        Optional<Transaction> found = manager.getTransactionById(id);
        if (found.isEmpty()) {
            System.out.println("Transaction not found: " + id);
            return;
        }

        Transaction current = found.get();
        System.out.println("Editing: " + current);

        String amtInput = readText(sc, "New amount (Enter to keep " + current.getAmount() + "): ");
        double amount = amtInput.isEmpty() ? current.getAmount() : Double.parseDouble(amtInput);

        String catInput = readText(sc, "New category (Enter to keep " + current.getCategory() + "): ");
        String category = catInput.isEmpty() ? current.getCategory() : catInput;

        String dateInput = readText(sc, "New date YYYY-MM-DD (Enter to keep " + current.getDate() + "): ");
        LocalDate date = dateInput.isEmpty() ? current.getDate() : LocalDate.parse(dateInput);

        String descInput = readText(sc, "New description (Enter to keep \"" + current.getDescription() + "\"): ");
        String desc = descInput.isEmpty() ? current.getDescription() : descInput;

        Transaction updated;
        if (current instanceof Income) {
            Income inc = (Income) current;
            String srcInput = readText(sc, "New source (Enter to keep " + inc.getSource() + "): ");
            String source = srcInput.isEmpty() ? inc.getSource() : srcInput;
            boolean recurring = readBoolean(sc, "Recurring? y/n (Enter to keep " + inc.isRecurring() + "): ", inc.isRecurring());
            updated = new Income(inc.getId(), amount, category, date, desc, source, recurring);
        } else {
            Expense exp = (Expense) current;
            String modeInput = readText(sc, "New payment mode (Enter to keep " + exp.getPaymentMode() + "): ");
            String mode = modeInput.isEmpty() ? exp.getPaymentMode() : modeInput;
            String vendorInput = readText(sc, "New vendor (Enter to keep \"" + exp.getVendor() + "\"): ");
            String vendor = vendorInput.isEmpty() ? exp.getVendor() : vendorInput;
            updated = new Expense(exp.getId(), amount, category, date, desc, mode, vendor);
        }

        manager.replaceTransaction(updated);
        System.out.println("Updated -> " + updated);
    }

    private static void deleteFlow(Scanner sc, TransactionManager manager) {
        printList(manager.getAllTransactions());
        if (manager.isEmpty()) return;

        String id = readText(sc, "Enter Transaction ID to delete: ");
        boolean removed = manager.deleteTransaction(id);
        System.out.println(removed ? "Deleted " + id : "Transaction not found: " + id);
    }

    private static void loadSamples(TransactionManager manager) {
        manager.addTransaction(new Income(45000.00, "Salary", LocalDate.of(2026, 12, 1),
                "Monthly salary", "Employer", true));
        manager.addTransaction(new Income(5000.00, "Freelance", LocalDate.of(2026, 12, 10),
                "UI bug fix", "Client", false));
        manager.addTransaction(new Expense(450.00, "Food", LocalDate.of(2026, 12, 12),
                "Team lunch", "UPI", "Cafe Corner"));
        manager.addTransaction(new Expense(1200.00, "Transport", LocalDate.of(2026, 12, 15),
                "Monthly pass", "Card", "Metro Rail"));
        System.out.println("Loaded 4 sample transactions.");
    }

    private static void printList(List<Transaction> list) {
        if (list.isEmpty()) {
            System.out.println("No transactions found.");
            return;
        }
        System.out.println("\n--- Transactions (" + list.size() + ") ---");
        for (Transaction t : list) {
            System.out.println(t);
        }
    }

    private static String readText(Scanner sc, String prompt) {
        System.out.print(prompt);
        return sc.nextLine().trim();
    }

    private static double readDouble(Scanner sc, String prompt) {
        String raw = readText(sc, prompt);
        try {
            return Double.parseDouble(raw);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Please enter a valid numeric amount.");
        }
    }

    private static int readInt(Scanner sc, String prompt) {
        String raw = readText(sc, prompt);
        try {
            return Integer.parseInt(raw);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Please enter a valid whole number.");
        }
    }

    private static LocalDate readDate(Scanner sc, String prompt, boolean defaultToday) {
        String raw = readText(sc, prompt);
        if (raw.isEmpty() && defaultToday) {
            return LocalDate.now();
        }
        return LocalDate.parse(raw);
    }

    private static boolean readBoolean(Scanner sc, String prompt, boolean defaultValue) {
        String raw = readText(sc, prompt).toLowerCase();
        if (raw.isEmpty()) return defaultValue;
        if (raw.equals("y") || raw.equals("yes") || raw.equals("true")) return true;
        if (raw.equals("n") || raw.equals("no") || raw.equals("false")) return false;
        throw new IllegalArgumentException("Enter y or n.");
    }
}