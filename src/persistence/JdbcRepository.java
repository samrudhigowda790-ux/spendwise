package persistence;

import transaction.Expense;
import transaction.Income;
import transaction.Transaction;
import transaction.TransactionType;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * MySQL JDBC implementation of SpendWiseRepository.
 * Uses PreparedStatement and try-with-resources for all database operations.
 */
public class JdbcRepository implements SpendWiseRepository {

    private final DatabaseConnectionManager connectionManager;

    public JdbcRepository(DatabaseConnectionManager connectionManager) {
        if (connectionManager == null) {
            throw new IllegalArgumentException("DatabaseConnectionManager cannot be null.");
        }
        this.connectionManager = connectionManager;
    }

    @Override
    public String getBackendName() {
        return "MySQL (JDBC)";
    }

    @Override
    public List<CategoryRecord> loadCategories() {
        String sql = "SELECT category_id, category_name, category_type FROM categories ORDER BY category_id";
        List<CategoryRecord> result = new ArrayList<>();
        try (Connection conn = connectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                result.add(new CategoryRecord(
                        rs.getInt("category_id"),
                        rs.getString("category_name"),
                        rs.getString("category_type")
                ));
            }
            return result;
        } catch (SQLException e) {
            throw new PersistenceException("Failed to load categories from database: " + e.getMessage(), e);
        }
    }

    @Override
    public void saveCategory(CategoryRecord category) {
        String sql = "INSERT INTO categories (category_id, category_name, category_type) VALUES (?, ?, ?)";
        try (Connection conn = connectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, category.getCategoryId());
            ps.setString(2, category.getCategoryName());
            ps.setString(3, category.getCategoryType());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new PersistenceException("Failed to save category '" + category.getCategoryName() + "': " + e.getMessage(), e);
        }
    }

    @Override
    public void updateCategory(CategoryRecord category) {
        String sql = "UPDATE categories SET category_name = ?, category_type = ? WHERE category_id = ?";
        try (Connection conn = connectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, category.getCategoryName());
            ps.setString(2, category.getCategoryType());
            ps.setInt(3, category.getCategoryId());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new PersistenceException("Failed to update category ID " + category.getCategoryId() + ": " + e.getMessage(), e);
        }
    }

    @Override
    public void deleteCategory(int categoryId) {
        String sql = "DELETE FROM categories WHERE category_id = ?";
        try (Connection conn = connectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, categoryId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new PersistenceException("Failed to delete category ID " + categoryId + ": " + e.getMessage(), e);
        }
    }

    @Override
    public List<BudgetRecord> loadBudgets() {
        String sql = "SELECT category_name, month, budget_amount FROM budgets ORDER BY month, category_name";
        List<BudgetRecord> result = new ArrayList<>();
        try (Connection conn = connectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                result.add(new BudgetRecord(
                        rs.getString("category_name"),
                        rs.getString("month"),
                        rs.getDouble("budget_amount")
                ));
            }
            return result;
        } catch (SQLException e) {
            throw new PersistenceException("Failed to load budgets from database: " + e.getMessage(), e);
        }
    }

    @Override
    public void saveBudget(BudgetRecord budget) {
        String sql = "INSERT INTO budgets (category_name, month, budget_amount) VALUES (?, ?, ?)";
        try (Connection conn = connectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, budget.getCategoryName());
            ps.setString(2, budget.getMonth());
            ps.setDouble(3, budget.getBudgetAmount());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new PersistenceException("Failed to save budget: " + e.getMessage(), e);
        }
    }

    @Override
    public void updateBudget(String categoryName, String month, double newAmount) {
        String sql = "UPDATE budgets SET budget_amount = ? WHERE LOWER(category_name) = LOWER(?) AND month = ?";
        try (Connection conn = connectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setDouble(1, newAmount);
            ps.setString(2, categoryName);
            ps.setString(3, month);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new PersistenceException("Failed to update budget: " + e.getMessage(), e);
        }
    }

    @Override
    public void deleteBudget(String categoryName, String month) {
        String sql = "DELETE FROM budgets WHERE LOWER(category_name) = LOWER(?) AND month = ?";
        try (Connection conn = connectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, categoryName);
            ps.setString(2, month);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new PersistenceException("Failed to delete budget: " + e.getMessage(), e);
        }
    }

    @Override
    public List<Transaction> loadTransactions() {
        String sql = "SELECT id, type, amount, category_name, tx_date, description, "
                + "source, recurring, payment_mode, vendor FROM transactions ORDER BY tx_date DESC, id";
        List<Transaction> result = new ArrayList<>();
        try (Connection conn = connectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                result.add(mapRowToTransaction(rs));
            }
            return result;
        } catch (SQLException e) {
            throw new PersistenceException("Failed to load transactions from database: " + e.getMessage(), e);
        }
    }

    @Override
    public void saveTransaction(Transaction transaction) {
        String sql = "INSERT INTO transactions "
                + "(id, type, amount, category_name, tx_date, description, source, recurring, payment_mode, vendor) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = connectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            bindTransactionParams(ps, transaction, true);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new PersistenceException("Failed to save transaction '" + transaction.getId() + "': " + e.getMessage(), e);
        }
    }

    @Override
    public void updateTransaction(Transaction transaction) {
        String sql = "UPDATE transactions SET type = ?, amount = ?, category_name = ?, tx_date = ?, "
                + "description = ?, source = ?, recurring = ?, payment_mode = ?, vendor = ? WHERE id = ?";
        try (Connection conn = connectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            bindTransactionParams(ps, transaction, false);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new PersistenceException("Failed to update transaction '" + transaction.getId() + "': " + e.getMessage(), e);
        }
    }

    @Override
    public void deleteTransaction(String id) {
        String sql = "DELETE FROM transactions WHERE id = ?";
        try (Connection conn = connectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new PersistenceException("Failed to delete transaction '" + id + "': " + e.getMessage(), e);
        }
    }

    private Transaction mapRowToTransaction(ResultSet rs) throws SQLException {
        String id = rs.getString("id");
        TransactionType type = TransactionType.valueOf(rs.getString("type").toUpperCase());
        double amount = rs.getDouble("amount");
        String category = rs.getString("category_name");
        LocalDate date = rs.getDate("tx_date").toLocalDate();
        String description = rs.getString("description");

        if (type == TransactionType.INCOME) {
            String source = rs.getString("source");
            boolean recurring = rs.getBoolean("recurring");
            return new Income(id, amount, category, date, description, source, recurring);
        } else {
            String paymentMode = rs.getString("payment_mode");
            String vendor = rs.getString("vendor");
            return new Expense(id, amount, category, date, description, paymentMode, vendor);
        }
    }

    private void bindTransactionParams(PreparedStatement ps, Transaction tx, boolean isInsert) throws SQLException {
        int idx = 1;
        if (isInsert) {
            ps.setString(idx++, tx.getId());
        }
        ps.setString(idx++, tx.getType().name());
        ps.setDouble(idx++, tx.getAmount());
        ps.setString(idx++, tx.getCategory());
        ps.setDate(idx++, Date.valueOf(tx.getDate()));
        ps.setString(idx++, tx.getDescription());

        if (tx instanceof Income) {
            Income inc = (Income) tx;
            ps.setString(idx++, inc.getSource());
            ps.setBoolean(idx++, inc.isRecurring());
            ps.setNull(idx++, Types.VARCHAR);
            ps.setNull(idx++, Types.VARCHAR);
        } else {
            Expense exp = (Expense) tx;
            ps.setNull(idx++, Types.VARCHAR);
            ps.setBoolean(idx++, false);
            ps.setString(idx++, exp.getPaymentMode());
            ps.setString(idx++, exp.getVendor());
        }

        if (!isInsert) {
            ps.setString(idx, tx.getId());
        }
    }
}
