package persistence;

/**
 * Persistence DTO representing a Category row.
 */
public class CategoryRecord {
    private final int categoryId;
    private final String categoryName;
    private final String categoryType;

    public CategoryRecord(int categoryId, String categoryName, String categoryType) {
        this.categoryId = categoryId;
        this.categoryName = categoryName;
        this.categoryType = categoryType;
    }

    public int getCategoryId() {
        return categoryId;
    }

    public String getCategoryName() {
        return categoryName;
    }

    public String getCategoryType() {
        return categoryType;
    }
}
