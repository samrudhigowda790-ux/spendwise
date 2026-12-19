
import java.util.ArrayList;

public class CategoryManager {

    private ArrayList<Category> categories;

    public CategoryManager() {
        categories = new ArrayList<>();
    }

    // Add category
    
    public void addCategory(Category category) {

     for (Category c : categories) {

        if (c.getCategoryName().equalsIgnoreCase(
                category.getCategoryName())) {

            System.out.println("Category already exists!");
            return;
        }

        if (c.getCategoryId() == category.getCategoryId()) {

            System.out.println("Category ID already exists!");
            return;
        }
    }

     categories.add(category);
     System.out.println("Category added successfully!");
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
                categories.remove(c);
                System.out.println("Category deleted!");
                return;
            }
        }

        System.out.println("Category not found!");
    }

public boolean categoryExists(String categoryName) {

    for (Category c : categories) {

        if (c.getCategoryName().equalsIgnoreCase(categoryName)) {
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

public String getCategoryNameById(int id) {

    for (Category c : categories) {

        if (c.getCategoryId() == id) {
            return c.getCategoryName();
        }
    }

    return null;
}

}

