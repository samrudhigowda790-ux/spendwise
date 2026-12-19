package budget;

import validation.InputValidator;

public class Category {

    private int categoryId;
    private String categoryName;
    private String categoryType;
    private boolean builtIn;

    public Category(int categoryId, String categoryName) {
        this(categoryId, categoryName, "EXPENSE", DefaultCategories.isBuiltIn(categoryName, "EXPENSE"));
    }

    public Category(int categoryId, String categoryName, String categoryType) {
        this(categoryId, categoryName, categoryType, DefaultCategories.isBuiltIn(categoryName, categoryType));
    }

    public Category(int categoryId, String categoryName, String categoryType, boolean builtIn) {
        this.categoryId = InputValidator.validatePositiveId(categoryId, "Category ID");
        this.categoryName = InputValidator.validateRequiredText(categoryName, "Category Name");
        this.categoryType = InputValidator.parseTransactionType(categoryType).name();
        this.builtIn = builtIn;
    }

    public int getCategoryId() {
        return categoryId;
    }

    public String getCategoryName() {
        return categoryName;
    }

    public void setCategoryName(String categoryName) {
        this.categoryName = InputValidator.validateRequiredText(categoryName, "Category Name");
    }

    public String getCategoryType() {
        return categoryType;
    }

    public void setCategoryType(String categoryType) {
        this.categoryType = InputValidator.parseTransactionType(categoryType).name();
    }

    public boolean isBuiltIn() {
        return builtIn;
    }

    public void setBuiltIn(boolean builtIn) {
        this.builtIn = builtIn;
    }

    public void displayCategory() {
        System.out.println("Category ID: " + categoryId
                + " | Name: " + categoryName
                + " | Type: " + categoryType
                + (builtIn ? " [Built-in]" : " [Custom]"));
    }
}
