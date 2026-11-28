package pos.service;

import java.util.List;

import pos.domain.Category;
import pos.repository.CategoryRepository;
import pos.service.event.EventBus;
import pos.service.event.Topic;

/** Category use cases (legacy: CategoryManager.addCategory / getCategoryList). */
public class CategoryService {
    private final CategoryRepository categories;
    private final EventBus events;

    public CategoryService(CategoryRepository categories, EventBus events) {
        this.categories = categories;
        this.events = events;
    }

    public List<Category> listCategories() {
        return categories.findAll();
    }

    public Category addCategory(String id, String name) {
        if (id == null || id.isBlank())
            throw new ValidationException("Category ID is blank, please input again");
        String code = id.trim().toUpperCase();
        if (categories.findById(code).isPresent())
            throw new ValidationException("Category " + code + " already existed. Please input again");
        if (code.length() != 3)
            throw new ValidationException("Category ID must be three letter code");
        if (name == null || name.isBlank())
            throw new ValidationException("Category name is blank, please input again");

        Category category = new Category(code, name);
        categories.insert(category);
        events.publish(Topic.CATEGORY);
        return category;
    }
}
