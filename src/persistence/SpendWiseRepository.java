package persistence;

import transaction.Transaction;

import java.util.List;

/**
 * Unified persistence contract for SpendWise (Module D).
 * Implemented by JdbcRepository (MySQL) and FileRepository (local CSV fallback).
 */
public interface SpendWiseRepository {

    String getBackendName();

    // --- Categories ---
    List<CategoryRecord> loadCategories();

    void saveCategory(CategoryRecord category);

    void updateCategory(CategoryRecord category);

    void deleteCategory(int categoryId);

    // --- Budgets ---
    List<BudgetRecord> loadBudgets();

    void saveBudget(BudgetRecord budget);

    void updateBudget(String categoryName, String month, double newAmount);

    void deleteBudget(String categoryName, String month);

    // --- Transactions ---
    List<Transaction> loadTransactions();

    void saveTransaction(Transaction transaction);

    void updateTransaction(Transaction transaction);

    void deleteTransaction(String id);
}
