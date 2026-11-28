package pos.repository;

import java.util.List;
import java.util.Optional;

import pos.domain.Category;

public interface CategoryRepository {
    List<Category> findAll();
    Optional<Category> findById(String id);
    void insert(Category category);
}
