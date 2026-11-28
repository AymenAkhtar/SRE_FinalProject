package pos.ui.panel;

import static pos.ui.model.ListTableModel.col;

import java.awt.BorderLayout;
import java.awt.FlowLayout;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextField;

import pos.domain.Category;
import pos.domain.Member;
import pos.service.ReportService.TransactionRow;
import pos.service.Services;
import pos.service.event.Topic;
import pos.ui.common.Forms;
import pos.ui.model.ListTableModel;

/** View: the four legacy reports (category, product, transaction, member). */
public class ReportPanel extends JPanel {
    public ReportPanel(Services s) {
        super(new BorderLayout());
        JTabbedPane tabs = new JTabbedPane();

        tabs.addTab("Category Report", new JScrollPane(new JTable(
                new ListTableModel<Category>(col("ID", Category::getId), col("Name", Category::getName))
                        .bind(s.events(), Topic.CATEGORY, s.categories()::listCategories))));

        tabs.addTab("Product Report", new JScrollPane(new JTable(
                ProductPanel.productTableModel().bind(s.events(), Topic.PRODUCT, s.products()::listProducts))));

        tabs.addTab("Transaction Report", transactionTab(s));

        tabs.addTab("Member Report", new JScrollPane(new JTable(
                new ListTableModel<Member>(col("Name", Member::getName), col("Member ID", Member::getId),
                        col("Loyalty Points", Member::getLoyaltyPoints))
                        .bind(s.events(), Topic.MEMBER, s.members()::listMembers))));

        add(tabs, BorderLayout.CENTER);
    }

    private JPanel transactionTab(Services s) {
        var model = new ListTableModel<TransactionRow>(
                col("ID", TransactionRow::transactionId),
                col("Product ID", TransactionRow::productId),
                col("Product Name", TransactionRow::productName),
                col("Product Description", TransactionRow::productDescription),
                col("Member ID", TransactionRow::customerId),
                col("Qty", TransactionRow::quantity),
                col("Date", TransactionRow::date));
        JTextField from = new JTextField(10), to = new JTextField(10);
        Runnable refresh = () -> Forms.run(this, () -> model.setRows(s.reports().transactionReport(
                Forms.parseDateOrNull(from.getText(), "Start date"),
                Forms.parseDateOrNull(to.getText(), "End date"))));
        refresh.run();
        s.events().subscribe(Topic.TRANSACTION, t -> refresh.run());

        JButton get = new JButton("Get");
        get.addActionListener(e -> refresh.run());
        JPanel filter = new JPanel(new FlowLayout(FlowLayout.LEFT));
        filter.add(new JLabel("Start Date (yyyy-MM-dd):"));
        filter.add(from);
        filter.add(new JLabel("End Date:"));
        filter.add(to);
        filter.add(get);

        JPanel panel = new JPanel(new BorderLayout());
        panel.add(filter, BorderLayout.NORTH);
        panel.add(new JScrollPane(new JTable(model)), BorderLayout.CENTER);
        return panel;
    }
}
