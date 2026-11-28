package pos.service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import pos.domain.Customer;
import pos.domain.Money;
import pos.domain.Product;
import pos.domain.PublicCustomer;

/**
 * Sale in progress (before payment).
 *
 * Legacy Transaction played this role too, guarded by "if (id != null) return false"
 * in every setter and an isLoading flag. Separating the in-progress cart from
 * the completed {@link pos.domain.Transaction} removes those flags.
 */
public final class Cart {
    public record Line(Product product, int quantity) {
        public BigDecimal lineTotal() {
            return Money.of(product.getPrice().multiply(BigDecimal.valueOf(quantity)));
        }
    }

    private final Map<String, Line> lines = new LinkedHashMap<>();
    private Customer customer = PublicCustomer.getInstance();

    /** Adds a product; same product twice is merged into one line (legacy behaviour). */
    void add(Product product, int quantity) {
        if (quantity <= 0) throw new ValidationException("Quantity must be at least 1");
        Line existing = lines.get(product.getId());
        int newQuantity = quantity + (existing == null ? 0 : existing.quantity());
        if (newQuantity > product.getQuantity())
            throw new ValidationException("Exceeded inventory quantity.");
        lines.put(product.getId(), new Line(product, newQuantity));
    }

    void setCustomer(Customer customer) {
        this.customer = customer;
    }

    public Customer getCustomer() { return customer; }

    public List<Line> getLines() { return new ArrayList<>(lines.values()); }

    public boolean isEmpty() { return lines.isEmpty(); }

    public BigDecimal subtotal() {
        return lines.values().stream().map(Line::lineTotal).reduce(Money.ZERO, BigDecimal::add);
    }
}
