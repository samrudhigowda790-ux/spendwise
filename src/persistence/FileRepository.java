package persistence;

import transaction.Expense;
import transaction.Income;
import transaction.Transaction;
import transaction.TransactionType;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Zero-dependency local CSV file persistence implementation of SpendWiseRepository.
 * Used when MySQL is not configured or unavailable, ensuring data persists across restarts.
 */
public class FileRepository implements SpendWiseRepository {

    private final Path dataDir;
    private final Path categoriesFile;
    private final Path budgetsFile;
    private final Path transactionsFile;

    public FileRepository(String dataDirPath) {
        this.dataDir = Paths.get(dataDirPath == null || dataDirPath.trim().isEmpty() ? "data" : dataDirPath.trim());
        this.categoriesFile = dataDir.resolve("categories.csv");
        this.budgetsFile = dataDir.resolve("budgets.csv");
        this.transactionsFile = dataDir.resolve("transactions.csv");
        ensureDirectory();
    }

    @Override
    public String getBackendName() {
        return "Local File Storage (" + dataDir.toAbsolutePath() + ")";
    }

    private void ensureDirectory() {
        try {
            Files.createDirectories(dataDir);
        } catch (IOException e) {
            throw new PersistenceException("Failed to create data directory: " + dataDir, e);
        }
    }

    // --- Categories ---
    @Override
    public List<CategoryRecord> loadCategories() {
        List<CategoryRecord> list = new ArrayList<>();
        if (!Files.exists(categoriesFile)) {
            return list;
        }
        try (BufferedReader reader = Files.newBufferedReader(categoriesFile, StandardCharsets.UTF_8)) {
            String line;
            boolean header = true;
            while ((line = reader.readLine()) != null) {
                if (header) {
                    header = false;
                    continue;
                }
                if (line.trim().isEmpty()) continue;
                List<String> cols = parseCsvLine(line);
                if (cols.size() >= 3) {
                    list.add(new CategoryRecord(
                            Integer.parseInt(cols.get(0)),
                            cols.get(1),
                            cols.get(2)
                    ));
                }
            }
            return list;
        } catch (IOException | NumberFormatException e) {
            throw new PersistenceException("Failed to load categories from " + categoriesFile, e);
        }
    }

    @Override
    public void saveCategory(CategoryRecord category) {
        List<CategoryRecord> all = loadCategories();
        all.add(category);
        writeCategories(all);
    }

    @Override
    public void updateCategory(CategoryRecord category) {
        List<CategoryRecord> all = loadCategories();
        for (int i = 0; i < all.size(); i++) {
            if (all.get(i).getCategoryId() == category.getCategoryId()) {
                all.set(i, category);
                break;
            }
        }
        writeCategories(all);
    }

    @Override
    public void deleteCategory(int categoryId) {
        List<CategoryRecord> all = loadCategories();
        all.removeIf(c -> c.getCategoryId() == categoryId);
        writeCategories(all);
    }

    private void writeCategories(List<CategoryRecord> list) {
        List<String> lines = new ArrayList<>();
        lines.add("category_id,category_name,category_type");
        for (CategoryRecord c : list) {
            lines.add(String.join(",",
                    String.valueOf(c.getCategoryId()),
                    escapeCsv(c.getCategoryName()),
                    escapeCsv(c.getCategoryType())
            ));
        }
        writeLinesAtomically(categoriesFile, lines);
    }

    // --- Budgets ---
    @Override
    public List<BudgetRecord> loadBudgets() {
        List<BudgetRecord> list = new ArrayList<>();
        if (!Files.exists(budgetsFile)) {
            return list;
        }
        try (BufferedReader reader = Files.newBufferedReader(budgetsFile, StandardCharsets.UTF_8)) {
            String line;
            boolean header = true;
            while ((line = reader.readLine()) != null) {
                if (header) {
                    header = false;
                    continue;
                }
                if (line.trim().isEmpty()) continue;
                List<String> cols = parseCsvLine(line);
                if (cols.size() >= 3) {
                    list.add(new BudgetRecord(
                            cols.get(0),
                            cols.get(1),
                            Double.parseDouble(cols.get(2))
                    ));
                }
            }
            return list;
        } catch (IOException | NumberFormatException e) {
            throw new PersistenceException("Failed to load budgets from " + budgetsFile, e);
        }
    }

    @Override
    public void saveBudget(BudgetRecord budget) {
        List<BudgetRecord> all = loadBudgets();
        all.add(budget);
        writeBudgets(all);
    }

    @Override
    public void updateBudget(String categoryName, String month, double newAmount) {
        List<BudgetRecord> all = loadBudgets();
        for (int i = 0; i < all.size(); i++) {
            BudgetRecord b = all.get(i);
            if (b.getCategoryName().equalsIgnoreCase(categoryName) && b.getMonth().equalsIgnoreCase(month)) {
                all.set(i, new BudgetRecord(b.getCategoryName(), b.getMonth(), newAmount));
                break;
            }
        }
        writeBudgets(all);
    }

    @Override
    public void deleteBudget(String categoryName, String month) {
        List<BudgetRecord> all = loadBudgets();
        all.removeIf(b -> b.getCategoryName().equalsIgnoreCase(categoryName) && b.getMonth().equalsIgnoreCase(month));
        writeBudgets(all);
    }

    private void writeBudgets(List<BudgetRecord> list) {
        List<String> lines = new ArrayList<>();
        lines.add("category_name,month,budget_amount");
        for (BudgetRecord b : list) {
            lines.add(String.join(",",
                    escapeCsv(b.getCategoryName()),
                    escapeCsv(b.getMonth()),
                    String.valueOf(b.getBudgetAmount())
            ));
        }
        writeLinesAtomically(budgetsFile, lines);
    }

    // --- Transactions ---
    @Override
    public List<Transaction> loadTransactions() {
        List<Transaction> list = new ArrayList<>();
        if (!Files.exists(transactionsFile)) {
            return list;
        }
        try (BufferedReader reader = Files.newBufferedReader(transactionsFile, StandardCharsets.UTF_8)) {
            String line;
            boolean header = true;
            while ((line = reader.readLine()) != null) {
                if (header) {
                    header = false;
                    continue;
                }
                if (line.trim().isEmpty()) continue;
                List<String> cols = parseCsvLine(line);
                if (cols.size() >= 10) {
                    String id = cols.get(0);
                    TransactionType type = TransactionType.valueOf(cols.get(1).toUpperCase());
                    double amount = Double.parseDouble(cols.get(2));
                    String category = cols.get(3);
                    LocalDate date = LocalDate.parse(cols.get(4));
                    String description = cols.get(5);
                    if (type == TransactionType.INCOME) {
                        String source = cols.get(6);
                        boolean recurring = Boolean.parseBoolean(cols.get(7));
                        list.add(new Income(id, amount, category, date, description, source, recurring));
                    } else {
                        String paymentMode = cols.get(8);
                        String vendor = cols.get(9);
                        list.add(new Expense(id, amount, category, date, description, paymentMode, vendor));
                    }
                }
            }
            return list;
        } catch (IOException | IllegalArgumentException e) {
            throw new PersistenceException("Failed to load transactions from " + transactionsFile, e);
        }
    }

    @Override
    public void saveTransaction(Transaction transaction) {
        List<Transaction> all = loadTransactions();
        all.add(transaction);
        writeTransactions(all);
    }

    @Override
    public void updateTransaction(Transaction transaction) {
        List<Transaction> all = loadTransactions();
        for (int i = 0; i < all.size(); i++) {
            if (all.get(i).getId().equalsIgnoreCase(transaction.getId())) {
                all.set(i, transaction);
                break;
            }
        }
        writeTransactions(all);
    }

    @Override
    public void deleteTransaction(String id) {
        List<Transaction> all = loadTransactions();
        all.removeIf(t -> t.getId().equalsIgnoreCase(id));
        writeTransactions(all);
    }

    private void writeTransactions(List<Transaction> list) {
        List<String> lines = new ArrayList<>();
        lines.add("id,type,amount,category_name,tx_date,description,source,recurring,payment_mode,vendor");
        for (Transaction t : list) {
            String source = "";
            String recurring = "false";
            String paymentMode = "";
            String vendor = "";
            if (t instanceof Income) {
                Income inc = (Income) t;
                source = inc.getSource();
                recurring = String.valueOf(inc.isRecurring());
            } else if (t instanceof Expense) {
                Expense exp = (Expense) t;
                paymentMode = exp.getPaymentMode();
                vendor = exp.getVendor();
            }
            lines.add(String.join(",",
                    escapeCsv(t.getId()),
                    escapeCsv(t.getType().name()),
                    String.valueOf(t.getAmount()),
                    escapeCsv(t.getCategory()),
                    escapeCsv(t.getDate().toString()),
                    escapeCsv(t.getDescription()),
                    escapeCsv(source),
                    escapeCsv(recurring),
                    escapeCsv(paymentMode),
                    escapeCsv(vendor)
            ));
        }
        writeLinesAtomically(transactionsFile, lines);
    }

    private void writeLinesAtomically(Path target, List<String> lines) {
        ensureDirectory();
        Path temp = target.resolveSibling(target.getFileName().toString() + ".tmp");
        try (BufferedWriter writer = Files.newBufferedWriter(temp, StandardCharsets.UTF_8)) {
            for (String line : lines) {
                writer.write(line);
                writer.newLine();
            }
        } catch (IOException e) {
            throw new PersistenceException("Failed to write file: " + target, e);
        }
        try {
            Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException e) {
            try {
                Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING);
            } catch (IOException ex) {
                throw new PersistenceException("Failed to finalize file write: " + target, ex);
            }
        }
    }

    private static String escapeCsv(String value) {
        if (value == null) return "";
        boolean needsQuotes = value.contains(",") || value.contains("\"") || value.contains("\n") || value.contains("\r");
        String cleaned = value.replace("\r", " ").replace("\n", " ");
        if (needsQuotes) {
            return "\"" + cleaned.replace("\"", "\"\"") + "\"";
        }
        return cleaned;
    }

    private static List<String> parseCsvLine(String line) {
        List<String> fields = new ArrayList<>();
        StringBuilder sb = new StringBuilder();
        boolean inQuotes = false;
        for (int i = 0; i < line.length(); i++) {
            char ch = line.charAt(i);
            if (inQuotes) {
                if (ch == '"') {
                    if (i + 1 < line.length() && line.charAt(i + 1) == '"') {
                        sb.append('"');
                        i++;
                    } else {
                        inQuotes = false;
                    }
                } else {
                    sb.append(ch);
                }
            } else {
                if (ch == '"') {
                    inQuotes = true;
                } else if (ch == ',') {
                    fields.add(sb.toString());
                    sb.setLength(0);
                } else {
                    sb.append(ch);
                }
            }
        }
        fields.add(sb.toString());
        return fields;
    }
}
