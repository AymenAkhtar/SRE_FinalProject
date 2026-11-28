package pos.ui.panel;

import static pos.ui.model.ListTableModel.col;

import java.awt.BorderLayout;

import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;

import pos.domain.Member;
import pos.service.Services;
import pos.service.event.Topic;
import pos.ui.common.Forms;
import pos.ui.model.ListTableModel;

/** View: list members and register a new one. */
public class MemberPanel extends JPanel {
    public MemberPanel(Services s) {
        super(new BorderLayout());
        var model = new ListTableModel<Member>(
                col("Name", Member::getName),
                col("Member ID", Member::getId),
                col("Loyalty Points", Member::getLoyaltyPoints),
                col("First purchase done", m -> m.hasPurchased() ? "Yes" : "No"))
                .bind(s.events(), Topic.MEMBER, s.members()::listMembers);

        JTextField id = new JTextField(), name = new JTextField();
        JButton add = new JButton("Register Member");
        add.addActionListener(e -> {
            if (Forms.run(this, () -> s.members().register(id.getText(), name.getText()))) {
                id.setText("");
                name.setText("");
            }
        });

        JPanel south = new JPanel(new BorderLayout());
        south.add(Forms.form("Member ID:", id, "Name:", name), BorderLayout.CENTER);
        south.add(add, BorderLayout.SOUTH);
        add(new JScrollPane(new JTable(model)), BorderLayout.CENTER);
        add(south, BorderLayout.SOUTH);
    }
}
