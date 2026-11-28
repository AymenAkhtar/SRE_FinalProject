package pos.service;

import java.util.ArrayList;
import java.util.List;

import pos.domain.Product;
import pos.domain.Vendor;
import pos.repository.TransactionRunner;
import pos.repository.ProductRepository;
import pos.repository.VendorRepository;
import pos.service.event.EventBus;
import pos.service.event.Topic;

/**
 * Stock monitoring and purchase orders (legacy: ProductManager.generatePurchaseOrder,
 * which took row indexes of a Swing table instead of product IDs).
 */
public class InventoryService {
    private final ProductRepository products;
    private final VendorRepository vendors;
    private final TransactionRunner tx;
    private final EventBus events;

    public InventoryService(ProductRepository products, VendorRepository vendors,
                            TransactionRunner tx, EventBus events) {
        this.products = products;
        this.vendors = vendors;
        this.tx = tx;
        this.events = events;
    }

    public List<Product> understockedProducts() {
        return products.findAll().stream().filter(Product::isUnderstock).toList();
    }

    public List<Vendor> vendorsFor(String categoryId) {
        return vendors.findByCategory(categoryId);
    }

    /** Restocks the selected products (assumes immediate arrival, as in legacy). */
    public List<Product> generatePurchaseOrder(List<String> productIds) {
        if (productIds == null || productIds.isEmpty())
            throw new ValidationException("Please select at least one understocked product");

        List<Product> restocked = tx.inTransaction(() -> {
            List<Product> done = new ArrayList<>();
            for (String id : productIds) {
                Product p = products.findById(id)
                        .orElseThrow(() -> new ValidationException("No such product: " + id));
                if (p.restock()) {
                    products.updateQuantity(p);
                    done.add(p);
                }
            }
            return done;
        });
        events.publish(Topic.PRODUCT);
        return restocked;
    }
}
