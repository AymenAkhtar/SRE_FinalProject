package pos.ui.panel;

import static pos.ui.model.ListTableModel.col;

import java.awt.BorderLayout;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;

import pos.domain.Discount;
import pos.service.Services;
import pos.service.event.Topic;
import pos.ui.common.Forms;
import pos.ui.model.ListTableModel;

/** View: list discounts and add a new one. */
public class DiscountPanel extends JPanel {
    public DiscountPanel(Services s) {
        super(new BorderLayout());
        var model = new ListTableModel<Discount>(
                col("Code", Discount::getCode),
                col("Description", Discount::getDescription),
                col("Start Date", d -> d.getStartDate() == null ? "ALWAYS" : d.getStartDate()),
                col("Period (days)", d -> d.getPeriodDays() == null ? "ALWAYS" : d.getPeriodDays()),
                col("Percent", d -> d.getPercent().stripTrailingZeros().toPlainString() + "%"),
                col("Applies to", d -> d.isMemberOnly() ? "Members" : "All"))
                .bind(s.events(), Topic.DISCOUNT, s.discounts()::listDiscounts);

        JTextField code = new JTextField(), desc = new JTextField(), start = new JTextField(),
                period = new JTextField(), percent = new JTextField();
        JComboBox<Discount.Audience> audience = new JComboBox<>(Discount.Audience.values());

        JButton add = new JButton("Add Discount");
        add.addActionListener(e -> {
            boolean ok = Forms.run(this, () -> s.discounts().addDiscount(code.getText(), desc.getText(),
                    Forms.parseDateOrNull(start.getText(), "Start date"),
                    period.getText().isBlank() ? null : Forms.parseInt(period.getText(), "Period"),
                    Forms.parseMoney(percent.getText(), "Percent"),
                    (Discount.Audience) audience.getSelectedItem()));
            if (ok) for (JTextField f : new JTextField[] {code, desc, start, period, percent}) f.setText("");
        });

        JPanel south = new JPanel(new BorderLayout());
        south.add(Forms.form("Code:", code, "Description:", desc,
                "Start date (yyyy-MM-dd, blank = always):", start,
                "Period in days (blank = always):", period, "Percent:", percent,
                "Applies to:", audience), BorderLayout.CENTER);
        south.add(add, BorderLayout.SOUTH);
        add(new JScrollPane(new JTable(model)), BorderLayout.CENTER);
        add(south, BorderLayout.SOUTH);
    }
}
