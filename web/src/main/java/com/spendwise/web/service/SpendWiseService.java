package com.spendwise.web.service;

import analytics.CategoryAnalysis;
import analytics.MonthlySummary;
import analytics.SavingsCalculator;
import budget.Budget;
import budget.BudgetManager;
import budget.Category;
import budget.CategoryManager;
import com.spendwise.web.dto.BudgetRequest;
import com.spendwise.web.dto.BudgetResponse;
import com.spendwise.web.dto.CategoryRequest;
import com.spendwise.web.dto.CategoryResponse;
import com.spendwise.web.dto.TransactionRequest;
import com.spendwise.web.dto.TransactionResponse;
import org.springframework.stereotype.Service;
import transaction.Expense;
import transaction.Income;
import transaction.Transaction;
import transaction.TransactionManager;
import transaction.TransactionType;
import validation.InputValidator;
import validation.ValidationException;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.TreeMap;

@Service
public class SpendWiseService {

    private final CategoryManager categoryManager;
    private final BudgetManager budgetManager;
    private final TransactionManager transactionManager;

    public SpendWiseService(CategoryManager categoryManager,
                            BudgetManager budgetManager,
                            TransactionManager transactionManager) {
        this.categoryManager = categoryManager;
        this.budgetManager = budgetManager;
        this.transactionManager = transactionManager;
    }

    // --- Transactions ---

    public synchronized List<TransactionResponse> listTransactions(String type, String category, String month, String search) {
        return listTransactions(type, category, month, search, null, null);
    }

    public synchronized List<TransactionResponse> listTransactions(String type, String category, String month,
                                                                 String search, String startDate, String endDate) {
        List<Transaction> all = transactionManager.getAllTransactions();
        List<TransactionResponse> result = new ArrayList<>();
        TransactionType filterType = (type != null && !type.trim().isEmpty())
                ? InputValidator.parseTransactionType(type) : null;
        YearMonth filterMonth = (month != null && !month.trim().isEmpty())
                ? InputValidator.parseMonth(month) : null;
        LocalDate fromDate = (startDate != null && !startDate.trim().isEmpty())
                ? InputValidator.parseDate(startDate, false) : null;
        LocalDate toDate = (endDate != null && !endDate.trim().isEmpty())
                ? InputValidator.parseDate(endDate, false) : null;
        String filterCategory = (category != null && !category.trim().isEmpty())
                ? category.trim() : null;
        String q = (search != null && !search.trim().isEmpty())
                ? search.trim().toLowerCase() : null;

        for (Transaction t : all) {
            if (filterType != null && t.getType() != filterType) continue;
            if (filterCategory != null && !t.getCategory().equalsIgnoreCase(filterCategory)) continue;
            if (filterMonth != null && !YearMonth.from(t.getDate()).equals(filterMonth)) continue;
            if (fromDate != null && t.getDate().isBefore(fromDate)) continue;
            if (toDate != null && t.getDate().isAfter(toDate)) continue;
            if (q != null) {
                String haystack = (t.getId() + " " + t.getCategory() + " " + t.getDescription() + " " + t.getExtraDetail()).toLowerCase();
                if (!haystack.contains(q)) continue;
            }
            result.add(TransactionResponse.from(t));
        }
        result.sort(Comparator.comparing(TransactionResponse::getDate).reversed()
                .thenComparing(TransactionResponse::getId));
        return result;
    }

    public synchronized String exportTransactionsCsv() {
        List<TransactionResponse> all = listTransactions(null, null, null, null);
        StringBuilder sb = new StringBuilder();
        sb.append("ID,Date,Type,Category,Amount,Description,Details\n");
        for (TransactionResponse tx : all) {
            sb.append(csvCell(tx.getId())).append(',')
              .append(csvCell(tx.getDate())).append(',')
              .append(csvCell(tx.getType())).append(',')
              .append(csvCell(tx.getCategory())).append(',')
              .append(tx.getAmount()).append(',')
              .append(csvCell(tx.getDescription())).append(',')
              .append(csvCell(tx.getExtraDetail())).append('\n');
        }
        return sb.toString();
    }

    private static String csvCell(String val) {
        if (val == null) return "";
        String cleaned = val.replace("\r", " ").replace("\n", " ");
        if (cleaned.contains(",") || cleaned.contains("\"")) {
            return "\"" + cleaned.replace("\"", "\"\"") + "\"";
        }
        return cleaned;
    }

    public synchronized TransactionResponse getTransaction(String id) {
        Transaction tx = transactionManager.getTransactionById(id)
                .orElseThrow(() -> new NoSuchElementException("Transaction not found: " + id));
        return TransactionResponse.from(tx);
    }

    public synchronized TransactionResponse createTransaction(TransactionRequest req) {
        if (req == null) throw new ValidationException("Request body cannot be empty.");
        TransactionType type = InputValidator.parseTransactionType(req.getType());
        if (req.getAmount() == null) throw new ValidationException("Amount is required.");
        double amount = InputValidator.validatePositiveAmount(req.getAmount(), "Amount");
        String category = InputValidator.validateRequiredText(req.getCategory(), "Category");
        LocalDate date = InputValidator.parseDate(req.getDate(), false);
        String description = InputValidator.normalizeOptionalText(req.getDescription());

        validateCategoryForTransaction(category, type);

        Transaction created;
        if (type == TransactionType.INCOME) {
            String source = InputValidator.normalizeOptionalText(req.getSource());
            boolean recurring = Boolean.TRUE.equals(req.getRecurring());
            created = new Income(amount, category, date, description, source, recurring);
        } else {
            String mode = InputValidator.normalizeOptionalText(req.getPaymentMode());
            String vendor = InputValidator.normalizeOptionalText(req.getVendor());
            created = new Expense(amount, category, date, description, mode, vendor);
        }

        transactionManager.addTransaction(created);
        budgetManager.syncExpensesFromTransactions(transactionManager.getAllTransactions());
        return TransactionResponse.from(created);
    }

    public synchronized TransactionResponse updateTransaction(String id, TransactionRequest req) {
        if (req == null) throw new ValidationException("Request body cannot be empty.");
        Transaction existing = transactionManager.getTransactionById(id)
                .orElseThrow(() -> new NoSuchElementException("Transaction not found: " + id));

        TransactionType type = (req.getType() != null && !req.getType().trim().isEmpty())
                ? InputValidator.parseTransactionType(req.getType())
                : existing.getType();
        if (req.getAmount() == null) throw new ValidationException("Amount is required.");
        double amount = InputValidator.validatePositiveAmount(req.getAmount(), "Amount");
        String category = InputValidator.validateRequiredText(req.getCategory(), "Category");
        LocalDate date = InputValidator.parseDate(req.getDate(), false);
        String description = InputValidator.normalizeOptionalText(req.getDescription());

        validateCategoryForTransaction(category, type);

        Transaction updated;
        if (type == TransactionType.INCOME) {
            String source = InputValidator.normalizeOptionalText(req.getSource());
            boolean recurring = Boolean.TRUE.equals(req.getRecurring());
            updated = new Income(existing.getId(), amount, category, date, description, source, recurring);
        } else {
            String mode = InputValidator.normalizeOptionalText(req.getPaymentMode());
            String vendor = InputValidator.normalizeOptionalText(req.getVendor());
            updated = new Expense(existing.getId(), amount, category, date, description, mode, vendor);
        }

        transactionManager.replaceTransaction(updated);
        budgetManager.syncExpensesFromTransactions(transactionManager.getAllTransactions());
        return TransactionResponse.from(updated);
    }

    public synchronized void deleteTransaction(String id) {
        boolean removed = transactionManager.deleteTransaction(id);
        if (!removed) {
            throw new NoSuchElementException("Transaction not found: " + id);
        }
        budgetManager.syncExpensesFromTransactions(transactionManager.getAllTransactions());
    }

    private void validateCategoryForTransaction(String category, TransactionType type) {
        if (!categoryManager.categoryExists(category)) {
            throw new ValidationException("Category '" + category + "' does not exist. Please create it first.");
        }
        if (!categoryManager.categoryExistsForType(category, type.name())) {
            throw new ValidationException("Category '" + category + "' is not an " + type.name() + " category.");
        }
    }

    // --- Categories ---

    public synchronized List<CategoryResponse> listCategories() {
        List<CategoryResponse> list = new ArrayList<>();
        List<Transaction> allTx = transactionManager.getAllTransactions();
        List<Budget> allBudgets = budgetManager.getBudgets();

        for (Category c : categoryManager.getAllCategories()) {
            int txCount = 0;
            double totalAmount = 0.0;
            for (Transaction t : allTx) {
                if (t.getCategory().equalsIgnoreCase(c.getCategoryName())
                        && t.getType().name().equalsIgnoreCase(c.getCategoryType())) {
                    txCount++;
                    totalAmount += t.getAmount();
                }
            }
            int budgetCount = 0;
            for (Budget b : allBudgets) {
                if (b.getCategoryName().equalsIgnoreCase(c.getCategoryName())) budgetCount++;
            }
            list.add(CategoryResponse.from(c, txCount, budgetCount, totalAmount));
        }
        return list;
    }

    public synchronized CategoryResponse createCategory(CategoryRequest req) {
        if (req == null) throw new ValidationException("Request body cannot be empty.");
        int id = (req.getId() != null) ? req.getId() : categoryManager.nextAvailableId();
        String name = InputValidator.validateRequiredText(req.getName(), "Category Name");
        String type = (req.getType() == null || req.getType().trim().isEmpty())
                ? "EXPENSE"
                : InputValidator.parseTransactionType(req.getType()).name();

        Category created = categoryManager.addCategoryStrict(id, name, type);
        return CategoryResponse.from(created, 0, 0, 0.0);
    }

    public synchronized CategoryResponse updateCategory(int id, CategoryRequest req) {
        if (req == null) throw new ValidationException("Request body cannot be empty.");
        Category existing = categoryManager.getCategoryById(id);
        if (existing == null) {
            throw new NoSuchElementException("Category not found with ID: " + id);
        }
        if (existing.isBuiltIn()) {
            throw new IllegalStateException("Built-in category '" + existing.getCategoryName() + "' cannot be modified.");
        }
        String newName = InputValidator.validateRequiredText(req.getName(), "Category Name");
        String newType = (req.getType() == null || req.getType().trim().isEmpty())
                ? existing.getCategoryType()
                : InputValidator.parseTransactionType(req.getType()).name();

        if (!existing.getCategoryName().equalsIgnoreCase(newName)
                && (!transactionManager.getByCategory(existing.getCategoryName()).isEmpty()
                || budgetManager.hasBudgetForCategory(existing.getCategoryName()))) {
            throw new IllegalStateException(
                    "Cannot rename category '" + existing.getCategoryName()
                            + "' while transactions or budgets reference it.");
        }
        if (!existing.getCategoryType().equalsIgnoreCase(newType)
                && !transactionManager.getByCategory(existing.getCategoryName()).isEmpty()) {
            throw new IllegalStateException(
                    "Cannot change category type while transactions reference '" + existing.getCategoryName() + "'.");
        }

        Category updated = categoryManager.updateCategory(id, newName, newType);
        return CategoryResponse.from(updated,
                transactionManager.getByCategory(updated.getCategoryName()).size(),
                budgetManager.hasBudgetForCategory(updated.getCategoryName()) ? 1 : 0,
                0.0);
    }

    public synchronized void deleteCategory(int id) {
        Category existing = categoryManager.getCategoryById(id);
        if (existing == null) {
            throw new NoSuchElementException("Category not found with ID: " + id);
        }
        if (existing.isBuiltIn()) {
            throw new IllegalStateException("Built-in category '" + existing.getCategoryName() + "' cannot be deleted.");
        }
        String name = existing.getCategoryName();
        if (budgetManager.hasBudgetForCategory(name)) {
            throw new IllegalStateException("Cannot delete category '" + name + "' because it has an existing budget.");
        }
        if (!transactionManager.getByCategory(name).isEmpty()) {
            throw new IllegalStateException("Cannot delete category '" + name + "' because it has existing transactions.");
        }
        categoryManager.deleteCategory(id);
    }

    // --- Budgets ---

    public synchronized List<BudgetResponse> listBudgets(String month) {
        budgetManager.syncExpensesFromTransactions(transactionManager.getAllTransactions());
        YearMonth filterMonth = (month != null && !month.trim().isEmpty())
                ? InputValidator.parseMonth(month) : null;

        List<BudgetResponse> list = new ArrayList<>();
        for (Budget b : budgetManager.getBudgets()) {
            if (filterMonth != null && !b.getMonth().equals(filterMonth.toString())) continue;
            list.add(BudgetResponse.from(b));
        }
        list.sort(Comparator.comparing(BudgetResponse::getMonth).reversed()
                .thenComparing(BudgetResponse::getCategory));
        return list;
    }

    public synchronized BudgetResponse createBudget(BudgetRequest req) {
        if (req == null) throw new ValidationException("Request body cannot be empty.");
        String category = InputValidator.validateRequiredText(req.getCategory(), "Category");
        if (!categoryManager.categoryExists(category)) {
            throw new ValidationException("Category '" + category + "' does not exist. Please create it first.");
        }
        if (!categoryManager.categoryExistsForType(category, "EXPENSE")) {
            throw new ValidationException("Budgets can only be set for EXPENSE categories.");
        }
        if (req.getAmount() == null) throw new ValidationException("Budget amount is required.");
        double amount = InputValidator.validatePositiveAmount(req.getAmount(), "Budget amount");
        String month = InputValidator.validateMonthString(req.getMonth());

        if (budgetManager.getBudget(category, month) != null) {
            throw new IllegalStateException("Budget already exists for " + category + " in " + month + ".");
        }

        Budget budget = new Budget(category, amount, month);
        budgetManager.addBudget(budget);
        budgetManager.syncExpensesFromTransactions(transactionManager.getAllTransactions());
        return BudgetResponse.from(budgetManager.getBudget(category, month));
    }

    public synchronized BudgetResponse updateBudget(String id, BudgetRequest req) {
        if (req == null) throw new ValidationException("Request body cannot be empty.");
        String[] parts = BudgetResponse.decodeId(id);
        String category = parts[0];
        String month = parts[1];

        Budget existing = budgetManager.getBudget(category, month);
        if (existing == null) {
            throw new NoSuchElementException("Budget not found for " + category + " in " + month + ".");
        }
        if (req.getAmount() == null) throw new ValidationException("Budget amount is required.");
        double newAmount = InputValidator.validatePositiveAmount(req.getAmount(), "Budget amount");

        budgetManager.editBudget(category, month, newAmount);
        budgetManager.syncExpensesFromTransactions(transactionManager.getAllTransactions());
        return BudgetResponse.from(budgetManager.getBudget(category, month));
    }

    public synchronized void deleteBudget(String id) {
        String[] parts = BudgetResponse.decodeId(id);
        String category = parts[0];
        String month = parts[1];
        if (budgetManager.getBudget(category, month) == null) {
            throw new NoSuchElementException("Budget not found for " + category + " in " + month + ".");
        }
        budgetManager.deleteBudget(category, month);
    }

    // --- Analytics (delegating to Module C) ---

    public synchronized Map<String, Object> getDashboardData(String monthParam) {
        YearMonth targetMonth = (monthParam != null && !monthParam.trim().isEmpty())
                ? InputValidator.parseMonth(monthParam)
                : YearMonth.now();

        List<Transaction> all = transactionManager.getAllTransactions();
        budgetManager.syncExpensesFromTransactions(all);

        double overallIncome = SavingsCalculator.calculateTotalIncome(all);
        double overallExpense = SavingsCalculator.calculateTotalExpense(all);
        double totalBalance = SavingsCalculator.calculateSavings(overallIncome, overallExpense);

        List<Transaction> monthly = MonthlySummary.filterByMonth(all, targetMonth);
        double monthIncome = SavingsCalculator.calculateTotalIncome(monthly);
        double monthExpense = SavingsCalculator.calculateTotalExpense(monthly);
        double monthSavings = SavingsCalculator.calculateSavings(monthIncome, monthExpense);

        YearMonth prevMonth = targetMonth.minusMonths(1);
        List<Transaction> prevMonthly = MonthlySummary.filterByMonth(all, prevMonth);
        double prevIncome = SavingsCalculator.calculateTotalIncome(prevMonthly);
        double prevExpense = SavingsCalculator.calculateTotalExpense(prevMonthly);

        Map<String, Double> categoryBreakdown = CategoryAnalysis.calculateCategoryTotals(monthly, TransactionType.EXPENSE);
        List<BudgetResponse> monthBudgets = listBudgets(targetMonth.toString());
        List<BudgetResponse> exceededBudgets = new ArrayList<>();
        for (BudgetResponse b : monthBudgets) {
            if ("EXCEEDED".equals(b.getStatus())) {
                exceededBudgets.add(b);
            }
        }

        List<TransactionResponse> recent = listTransactions(null, null, null, null);
        if (recent.size() > 6) {
            recent = recent.subList(0, 6);
        }

        double savingsRate = (monthIncome > 0)
                ? Math.round(((monthSavings / monthIncome) * 100.0) * 10.0) / 10.0
                : 0.0;

        List<Map<String, String>> insights = buildInsights(
                monthly, monthIncome, monthExpense, monthSavings, savingsRate,
                prevMonthly, prevExpense, categoryBreakdown, monthBudgets);

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("currentMonth", targetMonth.toString());
        payload.put("prevMonth", prevMonth.toString());
        payload.put("prevMonthIncome", prevIncome);
        payload.put("prevMonthExpenses", prevExpense);
        payload.put("prevMonthHasData", !prevMonthly.isEmpty());
        payload.put("totalBalance", totalBalance);
        payload.put("monthIncome", monthIncome);
        payload.put("monthExpenses", monthExpense);
        payload.put("monthSavings", monthSavings);
        payload.put("savingsRate", savingsRate);
        payload.put("insights", insights);
        payload.put("statusMessage", SavingsCalculator.getFinancialStatusMessage(monthSavings));
        payload.put("transactionCount", all.size());
        payload.put("monthTransactionCount", monthly.size());
        payload.put("monthlySeries", buildMonthlySeries(all, targetMonth));
        payload.put("categoryBreakdown", categoryBreakdown);
        payload.put("recentTransactions", recent);
        payload.put("budgets", monthBudgets);
        payload.put("exceededBudgets", exceededBudgets);
        return payload;
    }

    public synchronized Map<String, Object> getMonthlyAnalytics(String monthParam) {
        YearMonth month = (monthParam != null && !monthParam.trim().isEmpty())
                ? InputValidator.parseMonth(monthParam)
                : YearMonth.now();
        List<Transaction> all = transactionManager.getAllTransactions();
        List<Transaction> monthly = MonthlySummary.filterByMonth(all, month);

        double totalIncome = SavingsCalculator.calculateTotalIncome(monthly);
        double totalExpense = SavingsCalculator.calculateTotalExpense(monthly);
        double netSavings = SavingsCalculator.calculateSavings(totalIncome, totalExpense);
        Map<String, Double> categoryTotals = CategoryAnalysis.calculateCategoryTotals(monthly, TransactionType.EXPENSE);

        String highestCategory = null;
        double highestAmount = 0.0;
        for (Map.Entry<String, Double> entry : categoryTotals.entrySet()) {
            if (highestCategory == null || entry.getValue() > highestAmount) {
                highestCategory = entry.getKey();
                highestAmount = entry.getValue();
            }
        }

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("month", month.toString());
        payload.put("transactionCount", monthly.size());
        payload.put("totalIncome", totalIncome);
        payload.put("totalExpenses", totalExpense);
        payload.put("netSavings", netSavings);
        payload.put("statusMessage", SavingsCalculator.getFinancialStatusMessage(netSavings));
        payload.put("highestExpenseCategory", highestCategory);
        payload.put("highestExpenseAmount", highestAmount);
        payload.put("categoryBreakdown", categoryTotals);
        payload.put("monthlySeries", buildMonthlySeries(all, month));
        return payload;
    }

    public synchronized Map<String, Object> getOverallAnalytics() {
        List<Transaction> all = transactionManager.getAllTransactions();
        double totalIncome = SavingsCalculator.calculateTotalIncome(all);
        double totalExpense = SavingsCalculator.calculateTotalExpense(all);
        double netBalance = SavingsCalculator.calculateSavings(totalIncome, totalExpense);
        Map<String, Double> categoryTotals = CategoryAnalysis.calculateCategoryTotals(all, TransactionType.EXPENSE);

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("totalTransactions", all.size());
        payload.put("totalIncome", totalIncome);
        payload.put("totalExpenses", totalExpense);
        payload.put("netBalance", netBalance);
        payload.put("statusMessage", SavingsCalculator.getFinancialStatusMessage(netBalance));
        payload.put("categoryBreakdown", categoryTotals);
        payload.put("monthlySeries", buildMonthlySeries(all, YearMonth.now()));
        return payload;
    }

    public synchronized Map<String, Object> getCategoryAnalytics(String monthParam) {
        List<Transaction> source = (monthParam != null && !monthParam.trim().isEmpty())
                ? MonthlySummary.filterByMonth(transactionManager.getAllTransactions(), InputValidator.parseMonth(monthParam))
                : transactionManager.getAllTransactions();
        Map<String, Double> expenseTotals = CategoryAnalysis.calculateCategoryTotals(source, TransactionType.EXPENSE);
        Map<String, Double> incomeTotals = CategoryAnalysis.calculateCategoryTotals(source, TransactionType.INCOME);

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("expenseCategories", expenseTotals);
        payload.put("incomeCategories", incomeTotals);
        payload.put("totalExpenses", SavingsCalculator.calculateTotalExpense(source));
        payload.put("totalIncome", SavingsCalculator.calculateTotalIncome(source));
        return payload;
    }

    public synchronized Map<String, Object> getBudgetAnalytics(String monthParam) {
        List<BudgetResponse> budgets = listBudgets(monthParam);
        double totalBudget = 0.0;
        double totalSpent = 0.0;
        int exceededCount = 0;
        for (BudgetResponse b : budgets) {
            totalBudget += b.getBudgetAmount();
            totalSpent += b.getSpentAmount();
            if ("EXCEEDED".equals(b.getStatus())) exceededCount++;
        }
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("budgets", budgets);
        payload.put("totalBudget", Math.round(totalBudget * 100.0) / 100.0);
        payload.put("totalSpent", Math.round(totalSpent * 100.0) / 100.0);
        payload.put("totalRemaining", Math.round((totalBudget - totalSpent) * 100.0) / 100.0);
        payload.put("exceededCount", exceededCount);
        return payload;
    }

    private List<Map<String, Object>> buildMonthlySeries(List<Transaction> all, YearMonth anchorMonth) {
        Map<YearMonth, List<Transaction>> grouped = new TreeMap<>();
        for (int i = 5; i >= 0; i--) {
            grouped.put(anchorMonth.minusMonths(i), new ArrayList<>());
        }
        for (Transaction t : all) {
            YearMonth ym = YearMonth.from(t.getDate());
            grouped.computeIfAbsent(ym, k -> new ArrayList<>()).add(t);
        }

        List<Map<String, Object>> series = new ArrayList<>();
        for (Map.Entry<YearMonth, List<Transaction>> entry : grouped.entrySet()) {
            double inc = SavingsCalculator.calculateTotalIncome(entry.getValue());
            double exp = SavingsCalculator.calculateTotalExpense(entry.getValue());
            Map<String, Object> point = new LinkedHashMap<>();
            point.put("month", entry.getKey().toString());
            point.put("income", inc);
            point.put("expenses", exp);
            point.put("savings", SavingsCalculator.calculateSavings(inc, exp));
            series.add(point);
        }
        return series;
    }

    private List<Map<String, String>> buildInsights(
            List<Transaction> monthly,
            double monthIncome,
            double monthExpense,
            double monthSavings,
            double savingsRate,
            List<Transaction> prevMonthly,
            double prevExpense,
            Map<String, Double> categoryBreakdown,
            List<BudgetResponse> monthBudgets) {

        List<Map<String, String>> insights = new ArrayList<>();
        if (monthly.isEmpty()) {
            return insights;
        }

        if (monthIncome > 0) {
            if (monthSavings < 0) {
                insights.add(Map.of(
                        "tone", "warning",
                        "title", "Expenses exceed income",
                        "detail", String.format("Your spending exceeded income by ₹%.2f this month.", Math.abs(monthSavings))
                ));
            } else {
                insights.add(Map.of(
                        "tone", "positive",
                        "title", String.format("%.1f%% savings rate", savingsRate),
                        "detail", String.format("You saved ₹%.2f out of ₹%.2f earned this month.", monthSavings, monthIncome)
                ));
            }
        }

        if (!prevMonthly.isEmpty() && prevExpense > 0) {
            double diffPct = ((monthExpense - prevExpense) / prevExpense) * 100.0;
            if (diffPct > 5.0) {
                insights.add(Map.of(
                        "tone", "warning",
                        "title", String.format("Spending up %.1f%%", diffPct),
                        "detail", String.format("Monthly expenses rose from ₹%.2f to ₹%.2f compared to last month.", prevExpense, monthExpense)
                ));
            } else if (diffPct < -5.0) {
                insights.add(Map.of(
                        "tone", "positive",
                        "title", String.format("Spending down %.1f%%", Math.abs(diffPct)),
                        "detail", String.format("You spent ₹%.2f less than last month.", prevExpense - monthExpense)
                ));
            }
        }

        String topCat = null;
        double topAmt = 0.0;
        for (Map.Entry<String, Double> e : categoryBreakdown.entrySet()) {
            if (topCat == null || e.getValue() > topAmt) {
                topCat = e.getKey();
                topAmt = e.getValue();
            }
        }
        if (topCat != null && monthExpense > 0) {
            double share = (topAmt / monthExpense) * 100.0;
            insights.add(Map.of(
                    "tone", "neutral",
                    "title", "Top category: " + topCat,
                    "detail", String.format("%s accounts for %.1f%% (₹%.2f) of this month's expenses.", topCat, share, topAmt)
            ));
        }

        for (BudgetResponse b : monthBudgets) {
            if ("EXCEEDED".equals(b.getStatus())) {
                insights.add(Map.of(
                        "tone", "warning",
                        "title", b.getCategory() + " budget exceeded",
                        "detail", String.format("Spent ₹%.2f against a ₹%.2f limit.", b.getSpentAmount(), b.getBudgetAmount())
                ));
            } else if ("APPROACHING".equals(b.getStatus())) {
                insights.add(Map.of(
                        "tone", "accent",
                        "title", b.getCategory() + " budget at " + String.format("%.0f%%", b.getUsagePercentage()),
                        "detail", String.format("₹%.2f remaining before reaching your monthly limit.", b.getRemainingAmount())
                ));
            }
        }
        return insights;
    }
}
