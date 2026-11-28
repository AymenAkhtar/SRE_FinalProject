package pos.service;

import java.math.BigDecimal;
import java.math.RoundingMode;

import pos.config.AppConfig;
import pos.domain.Money;

/**
 * Loyalty point rules in one place.
 *
 * Legacy: TransactionManager.POINT_TO_DOLLAR / DOLLAR_TO_POINT were public
 * constants used by Transaction, TransactionManager, ConfirmPaymentDialog and
 * ReceiptDialog, and the "max redeemable points" formula was duplicated.
 */
public final class LoyaltyPolicy {
    private final BigDecimal redeemValuePerPoint;
    private final BigDecimal dollarsPerEarnedPoint;

    public LoyaltyPolicy(BigDecimal redeemValuePerPoint, BigDecimal dollarsPerEarnedPoint) {
        this.redeemValuePerPoint = redeemValuePerPoint;
        this.dollarsPerEarnedPoint = dollarsPerEarnedPoint;
    }

    public static LoyaltyPolicy from(AppConfig config) {
        return new LoyaltyPolicy(config.getDecimal("loyalty.redeemValuePerPoint"),
                config.getDecimal("loyalty.dollarsPerEarnedPoint"));
    }

    public BigDecimal redeemValuePerPoint() { return redeemValuePerPoint; }
    public BigDecimal dollarsPerEarnedPoint() { return dollarsPerEarnedPoint; }

    /** Dollar value of redeemed points. */
    public BigDecimal valueOf(int points) {
        return Money.of(redeemValuePerPoint.multiply(BigDecimal.valueOf(points)));
    }

    /** Points earned for a purchase: floor(subtotal / dollarsPerEarnedPoint), as in legacy. */
    public int pointsEarned(BigDecimal subtotal) {
        return subtotal.divide(dollarsPerEarnedPoint, 0, RoundingMode.FLOOR).intValue();
    }

    /**
     * Most points a member may redeem: never more than they own, and never
     * more than needed to pay the total (points cannot be turned into change).
     */
    public int maxRedeemable(int memberPoints, BigDecimal totalAfterDiscount) {
        int byTotal = totalAfterDiscount.divide(redeemValuePerPoint, 0, RoundingMode.FLOOR).intValue();
        return Math.max(0, Math.min(memberPoints, byTotal));
    }
}
