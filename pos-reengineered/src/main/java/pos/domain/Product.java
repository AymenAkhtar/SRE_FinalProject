package pos.domain;

import java.math.BigDecimal;
import java.util.Objects;

/**
 * A product sold in the store. ID format: CATEGORY/sequence, e.g. "CLO/1".
 *
 * Legacy differences: price was a double (rounding errors); the class also had
 * no knowledge of its category ID except through a parsed string.
 */
public final class Product {
    private final String id;
    private final String categoryId;
    private final String name;
    private final String description;
    private int quantity;
    private final BigDecimal price;
    private final int barcode;
    private final int reorderThreshold;
    private final int orderQuantity;

    public Product(String id, String categoryId, String name, String description, int quantity,
                   BigDecimal price, int barcode, int reorderThreshold, int orderQuantity) {
        this.id = Objects.requireNonNull(id);
        this.categoryId = Objects.requireNonNull(categoryId);
        this.name = name == null ? "" : name.trim();
        this.description = description == null ? "" : description.trim();
        this.quantity = quantity;
        this.price = Money.of(price);
        this.barcode = barcode;
        this.reorderThreshold = reorderThreshold;
        this.orderQuantity = orderQuantity;
    }

    public String getId() { return id; }
    public String getCategoryId() { return categoryId; }
    public String getName() { return name; }
    public String getDescription() { return description; }
    public int getQuantity() { return quantity; }
    public BigDecimal getPrice() { return price; }
    public int getBarcode() { return barcode; }
    public int getReorderThreshold() { return reorderThreshold; }
    public int getOrderQuantity() { return orderQuantity; }

    /** Same rule as legacy Product.isUnderstock(): quantity <= threshold. */
    public boolean isUnderstock() { return quantity <= reorderThreshold; }

    public void deductStock(int amount) {
        if (amount < 0) throw new IllegalArgumentException("Amount cannot be negative");
        if (amount > quantity) throw new IllegalArgumentException("Exceeded inventory quantity for " + id);
        quantity -= amount;
    }

    /** Same rule as legacy Product.restock(): only understocked items are reordered. */
    public boolean restock() {
        if (!isUnderstock()) return false;
        quantity += orderQuantity;
        return true;
    }

    @Override
    public boolean equals(Object o) { return o instanceof Product p && p.id.equals(id); }

    @Override
    public int hashCode() { return id.hashCode(); }
}
