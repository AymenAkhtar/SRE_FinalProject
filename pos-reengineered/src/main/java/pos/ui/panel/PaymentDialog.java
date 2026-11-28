package pos.ui.panel;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.FlowLayout;
import java.math.BigDecimal;

import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;

import pos.domain.Money;
import pos.service.Cart;
import pos.service.CheckoutResult;
import pos.service.CheckoutService;
import pos.service.PaymentSummary;
import pos.ui.common.Forms;

/**
 * Payment view. Legacy ConfirmPaymentDialog (286 lines) computed the maximum
 * redeemable points, capped redeem points against a dollar total, validated
 * decimal places by string indexing and tracked the balance itself. All of
 * that is now CheckoutService.quote(); this dialog only displays the summary.
 */
class PaymentDialog extends JDialog {
    private final CheckoutService checkout;
    private final Cart cart;
    private int redeemPoints = 0;
    private BigDecimal payment = BigDecimal.ZERO;
    private PaymentSummary summary;
    private CheckoutResult result;

    private final JLabel subtotal = new JLabel(), discount = new JLabel(), discountLabel = new JLabel(),
            total = new JLabel(), redeem = new JLabel(), redeemValue = new JLabel(), paid = new JLabel(),
            balance = new JLabel(), balanceLabel = new JLabel();
    private final JButton confirm = new JButton("Confirm");

    PaymentDialog(Component parent, CheckoutService checkout, Cart cart) {
        super(SwingUtilities.getWindowAncestor(parent), "Payment Details", ModalityType.APPLICATION_MODAL);
        this.checkout = checkout;
        this.cart = cart;
        boolean member = cart.getCustomer().isMember();

        JPanel figures = Forms.form("Subtotal:", subtotal, discountLabel, discount, "Total:", total,
                "Redeem (1 point = " + Money.format(checkout.loyaltyPolicy().redeemValuePerPoint()) + "):", redeem,
                "Redeem Value:", redeemValue, "Amount Paid:", paid, balanceLabel, balance);
        JButton redeemButton = new JButton("Redeem");
        redeemButton.setVisible(member);
        redeemButton.addActionListener(e -> askRedeem());
        JButton payButton = new JButton("Payment");
        payButton.addActionListener(e -> askPayment());
        confirm.addActionListener(e -> confirmSale());

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        buttons.add(redeemButton);
        buttons.add(payButton);
        buttons.add(confirm);

        setLayout(new BorderLayout());
        add(figures, BorderLayout.CENTER);
        add(buttons, BorderLayout.SOUTH);
        recalculate(0, BigDecimal.ZERO);
        pack();
        setLocationRelativeTo(parent);
    }

    private void askRedeem() {
        String input = JOptionPane.showInputDialog(this, new String[] {
                "Member point balance: " + ((pos.domain.Member) cart.getCustomer()).getLoyaltyPoints(),
                "Redeem points (max " + summary.maxRedeemablePoints() + "):"}, redeemPoints);
        if (input == null) return;
        Forms.run(this, () -> recalculate(Forms.parseInt(input, "Redeem points"), payment));
    }

    private void askPayment() {
        String input = JOptionPane.showInputDialog(this, "Enter Amount Paid by Customer ($):",
                payment.toPlainString());
        if (input == null) return;
        Forms.run(this, () -> recalculate(redeemPoints, Forms.parseMoney(input, "Amount paid")));
    }

    /** Asks the service for a new quote; only stores the inputs if they are valid. */
    private void recalculate(int newRedeem, BigDecimal newPayment) {
        summary = checkout.quote(cart, newRedeem, newPayment);
        redeemPoints = newRedeem;
        payment = newPayment;

        subtotal.setText(Money.format(summary.subtotal()));
        discountLabel.setText("Discount (" + summary.discountPercent().stripTrailingZeros().toPlainString()
                + "%" + (summary.discount() == null ? "" : ", " + summary.discount().getCode()) + "):");
        discount.setText(Money.format(summary.discountAmount()));
        total.setText(Money.format(summary.totalAfterDiscount()));
        redeem.setText(Integer.toString(summary.redeemPoints()));
        redeemValue.setText(Money.format(summary.redeemValue()));
        paid.setText(Money.format(summary.payment()));
        balanceLabel.setText(summary.isFullyPaid() ? "Change:" : "Balance:");
        balance.setText(Money.format(summary.isFullyPaid() ? summary.change() : summary.balance()));
        confirm.setEnabled(summary.isFullyPaid());
        pack();
    }

    private void confirmSale() {
        if (Forms.run(this, () -> result = checkout.checkout(cart, redeemPoints, payment))) dispose();
    }

    CheckoutResult getResult() { return result; }
}
