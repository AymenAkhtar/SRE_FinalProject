package pos.ui;

import javax.swing.JFrame;
import javax.swing.JTabbedPane;

import pos.service.Services;
import pos.ui.panel.CategoryPanel;
import pos.ui.panel.CheckoutPanel;
import pos.ui.panel.DiscountPanel;
import pos.ui.panel.InventoryPanel;
import pos.ui.panel.MemberPanel;
import pos.ui.panel.ProductPanel;
import pos.ui.panel.ReportPanel;

/** Main window with one tab per feature (same features as the legacy menu). */
public class MainFrame extends JFrame {
    public MainFrame(Services services) {
        super("Store POS (Reengineered)");
        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Checkout", new CheckoutPanel(services));
        tabs.addTab("New Category", new CategoryPanel(services));
        tabs.addTab("New Member", new MemberPanel(services));
        tabs.addTab("New Product", new ProductPanel(services));
        tabs.addTab("Inventory", new InventoryPanel(services));
        tabs.addTab("Discount", new DiscountPanel(services));
        tabs.addTab("Reports", new ReportPanel(services));
        add(tabs);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(900, 600);
        setLocationRelativeTo(null);
    }
}
