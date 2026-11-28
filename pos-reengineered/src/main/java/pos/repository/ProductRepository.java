package pos.repository;

import java.util.List;
import java.util.Optional;

import pos.domain.Product;

public interface ProductRepository {
    List<Product> findAll();
    Optional<Product> findById(String id);
    Optional<Product> findByBarcode(int barcode);
    /** Highest sequence number used in a category (0 if none), e.g. CLO/2 -> 2. */
    int maxSequence(String categoryId);
    void insert(Product product);
    /** Persists the current stock quantity. */
    void updateQuantity(Product product);
}
