package pos.ui.panel;

import java.awt.BorderLayout;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;

import pos.domain.Product;
import pos.domain.Vendor;
import pos.service.Services;
import pos.service.event.Topic;
import pos.ui.common.Forms;
import pos.ui.model.ListTableModel;

/** View: understocked products and purchase-order generation. */
public class InventoryPanel extends JPanel {
    public InventoryPanel(Services s) {
        super(new BorderLayout());
        ListTableModel<Product> model = ProductPanel.productTableModel()
                .bind(s.events(), Topic.PRODUCT, s.inventory()::understockedProducts);
        JTable table = new JTable(model);

        JButton order = new JButton("Generate Purchase Order for selected");
        order.addActionListener(e -> Forms.run(this, () -> {
            List<String> ids = new ArrayList<>();
            for (int row : table.getSelectedRows()) ids.add(model.getRow(table.convertRowIndexToModel(row)).getId());
            List<Product> restocked = s.inventory().generatePurchaseOrder(ids);
            String summary = restocked.stream().map(p -> {
                String vendor = s.inventory().vendorsFor(p.getCategoryId()).stream()
                        .findFirst().map(Vendor::name).orElse("no vendor on file");
                return p.getId() + " +" + p.getOrderQuantity() + " (vendor: " + vendor + ")";
            }).collect(Collectors.joining("\n"));
            JOptionPane.showMessageDialog(this, "Purchase order generated:\n" + summary);
        }));

        add(new JLabel("Products at or below their reorder threshold:"), BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);
        add(order, BorderLayout.SOUTH);
    }
}
