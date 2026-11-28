package pos.domain;

import java.math.BigDecimal;

/**
 * One line of a completed sale. The unit price is copied at the time of sale
 * (legacy only stored the product ID, so later price changes rewrote history).
 */
public record TransactionItem(String productId, int quantity, BigDecimal unitPrice) {
    public BigDecimal lineTotal() {
        return Money.of(unitPrice.multiply(BigDecimal.valueOf(quantity)));
    }
}
