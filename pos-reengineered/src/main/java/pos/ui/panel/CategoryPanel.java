package pos.ui.panel;

import static pos.ui.model.ListTableModel.col;

import java.awt.BorderLayout;

import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;

import pos.domain.Category;
import pos.service.Services;
import pos.service.event.Topic;
import pos.ui.common.Forms;
import pos.ui.model.ListTableModel;

/** View: list categories and add a new one. All rules are in CategoryService. */
public class CategoryPanel extends JPanel {
    public CategoryPanel(Services s) {
        super(new BorderLayout());
        var model = new ListTableModel<Category>(col("ID", Category::getId), col("Name", Category::getName))
                .bind(s.events(), Topic.CATEGORY, s.categories()::listCategories);

        JTextField id = new JTextField(), name = new JTextField();
        JButton add = new JButton("Add Category");
        add.addActionListener(e -> {
            if (Forms.run(this, () -> s.categories().addCategory(id.getText(), name.getText()))) {
                id.setText("");
                name.setText("");
            }
        });

        JPanel south = new JPanel(new BorderLayout());
        south.add(Forms.form("Category ID (3 letters):", id, "Name:", name), BorderLayout.CENTER);
        south.add(add, BorderLayout.SOUTH);
        add(new JScrollPane(new JTable(model)), BorderLayout.CENTER);
        add(south, BorderLayout.SOUTH);
    }
}
