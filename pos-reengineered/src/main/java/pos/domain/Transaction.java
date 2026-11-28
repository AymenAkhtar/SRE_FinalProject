package pos.domain;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * A completed, immutable sale.
 *
 * Legacy Transaction mixed three roles: shopping cart being built, Swing
 * TableModel, and persisted record (with "locked after id is set" checks in
 * every setter). Now: {@code Cart} (in-progress, service layer),
 * {@code Transaction} (completed record), and table models live in the UI.
 * Discount, payment and points are now persisted (legacy lost them).
 */
public record Transaction(
        Integer id,
        String customerId,
        LocalDate date,
        List<TransactionItem> items,
        String discountCode,
        BigDecimal discountPercent,
        BigDecimal subtotal,
        BigDecimal discountAmount,
        int redeemedPoints,
        BigDecimal redeemedValue,
        BigDecimal payment,
        BigDecimal change,
        int earnedPoints) {

    public Transaction {
        items = List.copyOf(items);
    }

    public Transaction withId(int newId) {
        return new Transaction(newId, customerId, date, items, discountCode, discountPercent, subtotal,
                discountAmount, redeemedPoints, redeemedValue, payment, change, earnedPoints);
    }

    public BigDecimal totalAfterDiscount() {
        return Money.of(subtotal.subtract(discountAmount));
    }
}
