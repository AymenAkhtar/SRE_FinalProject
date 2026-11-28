package pos.ui.panel;

import static pos.ui.model.ListTableModel.col;

import java.awt.BorderLayout;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;

import pos.domain.Category;
import pos.domain.Money;
import pos.domain.Product;
import pos.service.ProductService.ProductDraft;
import pos.service.Services;
import pos.service.event.Topic;
import pos.ui.common.Forms;
import pos.ui.model.ListTableModel;

/** View: list products and add a new one. */
public class ProductPanel extends JPanel {
    public ProductPanel(Services s) {
        super(new BorderLayout());
        var model = productTableModel()
                .bind(s.events(), Topic.PRODUCT, s.products()::listProducts);

        JComboBox<Category> category = new JComboBox<>();
        Runnable reloadCategories = () -> {
            category.removeAllItems();
            s.categories().listCategories().forEach(category::addItem);
        };
        reloadCategories.run();
        s.events().subscribe(Topic.CATEGORY, t -> reloadCategories.run());

        JTextField name = new JTextField(), desc = new JTextField(), qty = new JTextField(),
                price = new JTextField(), barcode = new JTextField(), threshold = new JTextField(),
                orderQty = new JTextField();

        JButton add = new JButton("Add Product");
        add.addActionListener(e -> Forms.run(this, () -> {
            Category c = (Category) category.getSelectedItem();
            Product p = s.products().addProduct(new ProductDraft(c == null ? null : c.getId(),
                    name.getText(), desc.getText(),
                    Forms.parseInt(qty.getText(), "Quantity"),
                    Forms.parseMoney(price.getText(), "Price"),
                    Forms.parseInt(barcode.getText(), "Bar code"),
                    Forms.parseInt(threshold.getText(), "Reorder threshold"),
                    Forms.parseInt(orderQty.getText(), "Order quantity")));
            for (JTextField f : new JTextField[] {name, desc, qty, price, barcode, threshold, orderQty}) f.setText("");
            javax.swing.JOptionPane.showMessageDialog(this, "Product " + p.getId() + " added.");
        }));

        JPanel south = new JPanel(new BorderLayout());
        south.add(Forms.form("Category:", category, "Name:", name, "Description:", desc,
                "Quantity available:", qty, "Price ($):", price, "Bar code:", barcode,
                "Reorder threshold:", threshold, "Order quantity:", orderQty), BorderLayout.CENTER);
        south.add(add, BorderLayout.SOUTH);
        add(new JScrollPane(new JTable(model)), BorderLayout.CENTER);
        add(south, BorderLayout.SOUTH);
    }

    /** Shared by the product, inventory and report screens (legacy duplicated it). */
    public static ListTableModel<Product> productTableModel() {
        return new ListTableModel<>(
                col("ID", Product::getId),
                col("Name", Product::getName),
                col("Description", Product::getDescription),
                col("Quantity Avl.", Product::getQuantity),
                col("Price", p -> Money.format(p.getPrice())),
                col("Bar Code", Product::getBarcode),
                col("Reorder Threshold", Product::getReorderThreshold),
                col("Order Quantity", Product::getOrderQuantity));
    }
}
