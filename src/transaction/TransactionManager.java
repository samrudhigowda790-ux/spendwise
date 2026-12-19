package transaction;

import persistence.SpendWiseRepository;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;

/**
 * Manages the in-memory list of Income and Expense transactions.
 * Exposes CRUD operations plus clean read/filter methods for other modules.
 */
public class TransactionManager {
    private final List<Transaction> transactions = new ArrayList<>();
    private SpendWiseRepository repository;

    public void setRepository(SpendWiseRepository repository) {
        this.repository = repository;
    }

    public void loadFromRepository() {
        if (repository != null) {
            loadTransactions(repository.loadTransactions());
        }
    }

    // --- Create ---
    public Transaction addTransaction(Transaction transaction) {
        if (transaction == null) {
            throw new IllegalArgumentException("Transaction cannot be null.");
        }
        if (findIndexById(transaction.getId()) != -1) {
            throw new IllegalArgumentException("Duplicate transaction ID: " + transaction.getId());
        }
        if (repository != null) {
            repository.saveTransaction(transaction);
        }
        transactions.add(transaction);
        return transaction;
    }

    // --- Read / View ---
    public List<Transaction> getAllTransactions() {
        return Collections.unmodifiableList(new ArrayList<>(transactions));
    }

    public Optional<Transaction> getTransactionById(String id) {
        int idx = findIndexById(id);
        return (idx == -1) ? Optional.empty() : Optional.of(transactions.get(idx));
    }

    public List<Income> getIncomes() {
        List<Income> result = new ArrayList<>();
        for (Transaction t : transactions) {
            if (t instanceof Income) {
                result.add((Income) t);
            }
        }
        return result;
    }

    public List<Expense> getExpenses() {
        List<Expense> result = new ArrayList<>();
        for (Transaction t : transactions) {
            if (t instanceof Expense) {
                result.add((Expense) t);
            }
        }
        return result;
    }

    public List<Transaction> getByType(TransactionType type) {
        if (type == null) {
            throw new IllegalArgumentException("Transaction type cannot be null.");
        }
        List<Transaction> result = new ArrayList<>();
        for (Transaction t : transactions) {
            if (t.getType() == type) {
                result.add(t);
            }
        }
        return result;
    }

    public List<Transaction> getByCategory(String category) {
        if (category == null || category.trim().isEmpty()) {
            throw new IllegalArgumentException("Category cannot be empty.");
        }
        String target = category.trim();
        List<Transaction> result = new ArrayList<>();
        for (Transaction t : transactions) {
            if (t.getCategory().equalsIgnoreCase(target)) {
                result.add(t);
            }
        }
        return result;
    }

    public List<Transaction> getByMonth(int year, int month) {
        validateMonth(month);
        List<Transaction> result = new ArrayList<>();
        for (Transaction t : transactions) {
            if (t.getDate().getYear() == year && t.getDate().getMonthValue() == month) {
                result.add(t);
            }
        }
        return result;
    }

    public List<Transaction> getByMonthAndType(int year, int month, TransactionType type) {
        validateMonth(month);
        if (type == null) {
            throw new IllegalArgumentException("Transaction type cannot be null.");
        }
        List<Transaction> result = new ArrayList<>();
        for (Transaction t : transactions) {
            if (t.getType() == type
                    && t.getDate().getYear() == year
                    && t.getDate().getMonthValue() == month) {
                result.add(t);
            }
        }
        return result;
    }

    // --- Update / Edit ---
    public boolean updateCommonFields(String id, double amount, String category,
                                      LocalDate date, String description) {
        int idx = findIndexById(id);
        if (idx == -1) {
            return false;
        }
        Transaction existing = transactions.get(idx);
        existing.setAmount(amount);
        existing.setCategory(category);
        existing.setDate(date);
        existing.setDescription(description);
        if (repository != null) {
            repository.updateTransaction(existing);
        }
        return true;
    }

    /**
     * Replaces an existing transaction matching updated.getId().
     * Supports updating subclass fields (source/paymentMode) or switching type while keeping the ID.
     */
    public boolean replaceTransaction(Transaction updated) {
        if (updated == null) {
            throw new IllegalArgumentException("Updated transaction cannot be null.");
        }
        int idx = findIndexById(updated.getId());
        if (idx == -1) {
            return false;
        }
        if (repository != null) {
            repository.updateTransaction(updated);
        }
        transactions.set(idx, updated);
        return true;
    }

    // --- Delete ---
    public boolean deleteTransaction(String id) {
        int idx = findIndexById(id);
        if (idx == -1) {
            return false;
        }
        if (repository != null) {
            repository.deleteTransaction(transactions.get(idx).getId());
        }
        transactions.remove(idx);
        return true;
    }

    // --- Hook for Member 4 (Persistence) ---
    /**
     * Atomically replaces the in-memory list with records restored from database/file.
     */
    public void loadTransactions(List<Transaction> savedTransactions) {
        if (savedTransactions == null) {
            throw new IllegalArgumentException("Transaction list cannot be null.");
        }
        List<Transaction> buffer = new ArrayList<>();
        Set<String> seenIds = new HashSet<>();
        for (Transaction t : savedTransactions) {
            if (t == null) {
                throw new IllegalArgumentException("Transaction list contains a null entry.");
            }
            String key = t.getId().toLowerCase(Locale.ROOT);
            if (!seenIds.add(key)) {
                throw new IllegalArgumentException("Duplicate transaction ID in loaded data: " + t.getId());
            }
            buffer.add(t);
        }
        transactions.clear();
        transactions.addAll(buffer);
    }

    public int size() {
        return transactions.size();
    }

    public boolean isEmpty() {
        return transactions.isEmpty();
    }

    private int findIndexById(String id) {
        if (id == null || id.trim().isEmpty()) {
            return -1;
        }
        String target = id.trim();
        for (int i = 0; i < transactions.size(); i++) {
            if (transactions.get(i).getId().equalsIgnoreCase(target)) {
                return i;
            }
        }
        return -1;
    }

    private void validateMonth(int month) {
        if (month < 1 || month > 12) {
            throw new IllegalArgumentException("Month must be between 1 and 12.");
        }
    }
}