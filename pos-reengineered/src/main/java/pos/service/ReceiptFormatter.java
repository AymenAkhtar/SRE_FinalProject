package pos.service;

import java.time.format.DateTimeFormatter;

import pos.domain.Money;

/**
 * Builds the plain-text receipt. Legacy ReceiptDialog (a Swing class) built
 * this string itself and read constants from TransactionManager.
 */
public class ReceiptFormatter {
    private static final String LINE = "%-6.6s %-7.7s %-30.30s %10s%n";
    private static final String TOTAL = "%-40.40s %15s%n";
    private final LoyaltyPolicy loyalty;

    public ReceiptFormatter(LoyaltyPolicy loyalty) {
        this.loyalty = loyalty;
    }

    public String format(CheckoutResult r) {
        PaymentSummary s = r.summary();
        StringBuilder sb = new StringBuilder();
        sb.append("********* Transaction ID: ").append(r.transaction().id()).append(" *********\n");
        sb.append("Issue Date: ").append(r.transaction().date().format(DateTimeFormatter.ofPattern("MM/dd/yyyy")))
          .append("\n\n");
        sb.append(String.format(LINE, "Qty", "ID", "Description", "Unit Price"));
        for (Cart.Line line : r.lines()) {
            sb.append(String.format(LINE, line.quantity(), line.product().getId(),
                    line.product().getDescription(), Money.format(line.product().getPrice())));
        }
        sb.append('\n');
        sb.append(String.format(TOTAL, "Subtotal:", Money.format(s.subtotal())));
        sb.append(String.format(TOTAL, "Discount (" + s.discountPercent().stripTrailingZeros().toPlainString() + "%):",
                "-" + Money.format(s.discountAmount())));
        sb.append(String.format(TOTAL, "Total:", Money.format(s.totalAfterDiscount())));
        if (r.memberPointBalance() != null) {
            sb.append(String.format(TOTAL, "Redeemed (1 point = " + Money.format(loyalty.redeemValuePerPoint()) + "):",
                    s.redeemPoints()));
            sb.append(String.format(TOTAL, "Redeemed Value:", Money.format(s.redeemValue())));
        }
        sb.append(String.format(TOTAL, "Cash:", Money.format(s.payment())));
        sb.append(String.format(TOTAL, "Change:", Money.format(s.change())));
        if (r.memberPointBalance() != null) {
            sb.append(String.format(TOTAL, "Credited (" + Money.format(loyalty.dollarsPerEarnedPoint())
                    + " = 1 point):", r.transaction().earnedPoints()));
            sb.append(String.format(TOTAL, "Point Balance:", r.memberPointBalance()));
            sb.append(String.format(TOTAL, "Membership ID:", r.transaction().customerId()));
        }
        return sb.toString();
    }
}
