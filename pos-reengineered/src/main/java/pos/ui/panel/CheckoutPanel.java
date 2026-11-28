package pos.ui.panel;

import static pos.ui.model.ListTableModel.col;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.util.stream.Collectors;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;

import pos.domain.Money;
import pos.service.Cart;
import pos.service.CheckoutResult;
import pos.service.Services;
import pos.ui.common.Forms;
import pos.ui.model.ListTableModel;

/**
 * Checkout view. It only collects input and shows results; every rule
 * (stock check, customer lookup, discount, points, payment) is in CheckoutService.
 *
 * Legacy CheckoutPanel was abstract; StoreApplication subclassed it
 * anonymously to override getProduct/getMember/getDiscount (inheritance used
 * as dependency injection). Now services are injected through the constructor.
 */
public class CheckoutPanel extends JPanel {
    private final Services s;
    private final ListTableModel<Cart.Line> cartModel = new ListTableModel<>(
            col("Qty", Cart.Line::quantity),
            col("ID", l -> l.product().getId()),
            col("Description", l -> l.product().getDescription()),
            col("Unit Price", l -> Money.format(l.product().getPrice())),
            col("Line Total", l -> Money.format(l.lineTotal())));

    private final JTextField productField = new JTextField(12);
    private final JTextField quantityField = new JTextField("1", 4);
    private final JLabel memberLabel = new JLabel("PUBLIC");
    private final JLabel subtotalLabel = new JLabel(Money.format(Money.ZERO));
    private final JButton payButton = new JButton("Proceed to Payment");
    private Cart cart;

    public CheckoutPanel(Services services) {
        super(new BorderLayout());
        this.s = services;

        JButton addItem = new JButton("Add Item");
        addItem.addActionListener(e -> addItem());
        productField.addActionListener(e -> addItem());
        quantityField.addActionListener(e -> addItem());
        JButton reset = new JButton("Reset");
        reset.addActionListener(e -> newCart());

        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT));
        top.add(new JLabel("Product ID:"));
        top.add(productField);
        top.add(new JLabel("Quantity:"));
        top.add(quantityField);
        top.add(addItem);
        top.add(reset);

        JButton member = new JButton("Membership");
        member.addActionListener(e -> chooseMember());
        payButton.addActionListener(e -> pay());

        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        bottom.add(new JLabel("Membership:"));
        bottom.add(memberLabel);
        bottom.add(member);
        bottom.add(new JLabel("   Subtotal:"));
        bottom.add(subtotalLabel);
        bottom.add(payButton);

        add(top, BorderLayout.NORTH);
        add(new JScrollPane(new JTable(cartModel)), BorderLayout.CENTER);
        add(bottom, BorderLayout.SOUTH);
        newCart();
    }

    private void addItem() {
        if (Forms.run(this, () -> s.checkout().addItem(cart, productField.getText(),
                Forms.parseInt(quantityField.getText(), "Quantity")))) {
            productField.setText("");
            quantityField.setText("1");
            refresh();
        }
    }

    private void chooseMember() {
        String id = JOptionPane.showInputDialog(this, "Membership ID (blank = public customer)",
                cart.getCustomer().isMember() ? cart.getCustomer().getId() : "");
        if (id == null) return;
        if (Forms.run(this, () -> s.checkout().setCustomer(cart, id))) refresh();
    }

    private void pay() {
        PaymentDialog dialog = new PaymentDialog(this, s.checkout(), cart);
        dialog.setVisible(true);
        CheckoutResult result = dialog.getResult();
        if (result == null) return;

        String receipt = s.receipts().format(result);
        System.out.println(receipt); // receipt printer stand-in, as in legacy Printer
        Object[] options = {"Print Receipt and Return", "Return"};
        int choice = JOptionPane.showOptionDialog(this, "Transaction Completed", "Transaction Completed",
                JOptionPane.DEFAULT_OPTION, JOptionPane.PLAIN_MESSAGE, null, options, options[0]);
        if (choice == 0) {
            JTextArea area = new JTextArea(receipt);
            area.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
            area.setEditable(false);
            JOptionPane.showMessageDialog(this, new JScrollPane(area), "Receipt", JOptionPane.PLAIN_MESSAGE);
        }
        if (!result.understockedProducts().isEmpty()) {
            String list = result.understockedProducts().stream()
                    .map(p -> p.getId() + "  (available: " + p.getQuantity() + ")")
                    .collect(Collectors.joining("\n"));
            JOptionPane.showMessageDialog(this, list, "Alert! Product Understock", JOptionPane.WARNING_MESSAGE);
        }
        newCart();
    }

    private void newCart() {
        cart = s.checkout().newCart();
        refresh();
    }

    private void refresh() {
        cartModel.setRows(cart.getLines());
        memberLabel.setText(cart.getCustomer().getId());
        subtotalLabel.setText(Money.format(cart.subtotal()));
        payButton.setEnabled(!cart.isEmpty());
    }
}
