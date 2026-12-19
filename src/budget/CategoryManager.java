package budget;

import persistence.CategoryRecord;
import persistence.SpendWiseRepository;
import validation.InputValidator;
import validation.ValidationException;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class CategoryManager {

    private final ArrayList<Category> categories;
    private SpendWiseRepository repository;

    public CategoryManager() {
        categories = new ArrayList<>();
    }

    public void setRepository(SpendWiseRepository repository) {
        this.repository = repository;
    }

    public void loadFromRepository() {
        if (repository == null) return;
        categories.clear();
        for (CategoryRecord rec : repository.loadCategories()) {
            boolean builtIn = DefaultCategories.isBuiltIn(rec.getCategoryName(), rec.getCategoryType());
            categories.add(new Category(rec.getCategoryId(), rec.getCategoryName(), rec.getCategoryType(), builtIn));
        }
    }

    /**
     * Ensures all built-in Income and Expense categories exist without creating duplicates.
     */
    public void ensureDefaultCategories() {
        for (String name : DefaultCategories.INCOME_CATEGORIES) {
            ensureSingleDefault(name, "INCOME");
        }
        for (String name : DefaultCategories.EXPENSE_CATEGORIES) {
            ensureSingleDefault(name, "EXPENSE");
        }
    }

    private void ensureSingleDefault(String name, String type) {
        if (!categoryExistsForType(name, type)) {
            int id = nextAvailableId();
            Category cat = new Category(id, name, type, true);
            if (repository != null) {
                repository.saveCategory(new CategoryRecord(cat.getCategoryId(), cat.getCategoryName(), cat.getCategoryType()));
            }
            categories.add(cat);
        }
    }

    // Add category
    public void addCategory(Category category) {
        if (category == null) {
            System.out.println("Category cannot be null!");
            return;
        }
        for (Category c : categories) {
            if (c.getCategoryName().equalsIgnoreCase(category.getCategoryName())
                    && c.getCategoryType().equalsIgnoreCase(category.getCategoryType())) {
                System.out.println("Category already exists!");
                return;
            }
            if (c.getCategoryId() == category.getCategoryId()) {
                System.out.println("Category ID already exists!");
                return;
            }
        }
        if (repository != null) {
            repository.saveCategory(new CategoryRecord(
                    category.getCategoryId(), category.getCategoryName(), category.getCategoryType()));
        }
        categories.add(category);
        System.out.println("Category added successfully!");
    }

    public Category addCategoryStrict(int id, String name, String type) {
        Category category = new Category(id, name, type, false);
        for (Category c : categories) {
            if (c.getCategoryName().equalsIgnoreCase(category.getCategoryName())
                    && c.getCategoryType().equalsIgnoreCase(category.getCategoryType())) {
                throw new ValidationException(
                        "Category '" + category.getCategoryName() + "' already exists for " + category.getCategoryType() + ".");
            }
            if (c.getCategoryId() == category.getCategoryId()) {
                throw new ValidationException("Category ID " + category.getCategoryId() + " already exists.");
            }
        }
        if (repository != null) {
            repository.saveCategory(new CategoryRecord(
                    category.getCategoryId(), category.getCategoryName(), category.getCategoryType()));
        }
        categories.add(category);
        return category;
    }

    public Category updateCategory(int id, String newName, String newType) {
        Category target = getCategoryById(id);
        if (target == null) {
            throw new ValidationException("Category not found with ID: " + id);
        }
        String validatedName = InputValidator.validateRequiredText(newName, "Category Name");
        String validatedType = InputValidator.parseTransactionType(newType).name();

        for (Category c : categories) {
            if (c.getCategoryId() != id
                    && c.getCategoryName().equalsIgnoreCase(validatedName)
                    && c.getCategoryType().equalsIgnoreCase(validatedType)) {
                throw new ValidationException(
                        "Another category with name '" + validatedName + "' already exists for " + validatedType + ".");
            }
        }

        if (repository != null) {
            repository.updateCategory(new CategoryRecord(id, validatedName, validatedType));
        }
        target.setCategoryName(validatedName);
        target.setCategoryType(validatedType);
        return target;
    }

    public int nextAvailableId() {
        int max = 0;
        for (Category c : categories) {
            if (c.getCategoryId() > max) {
                max = c.getCategoryId();
            }
        }
        return max + 1;
    }

    // View categories
    public void viewCategories() {
        if (categories.isEmpty()) {
            System.out.println("No categories available!");
            return;
        }
        for (Category c : categories) {
            c.displayCategory();
        }
    }

    // Delete category
    public void deleteCategory(int id) {
        for (Category c : categories) {
            if (c.getCategoryId() == id) {
                if (repository != null) {
                    repository.deleteCategory(id);
                }
                categories.remove(c);
                System.out.println("Category deleted!");
                return;
            }
        }
        System.out.println("Category not found!");
    }

    public boolean categoryExists(String categoryName) {
        if (categoryName == null) return false;
        for (Category c : categories) {
            if (c.getCategoryName().equalsIgnoreCase(categoryName.trim())) {
                return true;
            }
        }
        return false;
    }

    public boolean categoryExistsForType(String categoryName, String type) {
        if (categoryName == null || type == null) return false;
        for (Category c : categories) {
            if (c.getCategoryName().equalsIgnoreCase(categoryName.trim())
                    && c.getCategoryType().equalsIgnoreCase(type.trim())) {
                return true;
            }
        }
        return false;
    }

    public boolean categoryExistsById(int id) {
        for (Category c : categories) {
            if (c.getCategoryId() == id) {
                return true;
            }
        }
        return false;
    }

    public Category getCategoryById(int id) {
        for (Category c : categories) {
            if (c.getCategoryId() == id) {
                return c;
            }
        }
        return null;
    }

    public String getCategoryNameById(int id) {
        Category c = getCategoryById(id);
        return (c != null) ? c.getCategoryName() : null;
    }

    public List<Category> getAllCategories() {
        return Collections.unmodifiableList(categories);
    }
}
