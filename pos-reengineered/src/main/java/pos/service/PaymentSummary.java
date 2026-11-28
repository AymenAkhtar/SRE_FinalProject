package pos.service;

import java.math.BigDecimal;

import pos.domain.Discount;

/**
 * All money figures of a checkout, calculated once in the service layer.
 * Legacy recalculated these separately in Transaction, TransactionManager,
 * ConfirmPaymentDialog and ReceiptDialog.
 */
public record PaymentSummary(
        BigDecimal subtotal,
        Discount discount,            // may be null
        BigDecimal discountAmount,
        BigDecimal totalAfterDiscount,
        int redeemPoints,
        BigDecimal redeemValue,
        BigDecimal payment,
        int maxRedeemablePoints) {

    public BigDecimal discountPercent() {
        return discount == null ? BigDecimal.ZERO : discount.getPercent();
    }

    /** Amount still owed; negative means change is due. */
    public BigDecimal balance() {
        return totalAfterDiscount.subtract(payment).subtract(redeemValue);
    }

    public boolean isFullyPaid() {
        return balance().signum() <= 0;
    }

    public BigDecimal change() {
        return isFullyPaid() ? balance().negate() : BigDecimal.ZERO.setScale(2);
    }
}
