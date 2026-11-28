package pos.ui.model;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;

import javax.swing.SwingUtilities;
import javax.swing.table.AbstractTableModel;

import pos.service.event.EventBus;
import pos.service.event.Topic;

/**
 * One generic, read-only table model for every list in the UI.
 *
 * Refactoring: legacy had 9 near-identical anonymous AbstractTableModel
 * classes (in CategoryManager, ProductManager x2, MemberManager,
 * DiscountManager, TransactionManager, Transaction, ...), each with its own
 * COLUMN_NAMES array and switch(columnIndex). They also lived in the business
 * classes. Columns are now declared as data, and the model refreshes itself
 * when the service layer publishes a change (Observer).
 */
public class ListTableModel<T> extends AbstractTableModel {
    public record Column<T>(String name, Function<T, Object> value) {}

    private final List<Column<T>> columns;
    private List<T> rows = new ArrayList<>();

    @SafeVarargs
    public ListTableModel(Column<T>... columns) {
        this.columns = List.of(columns);
    }

    public static <T> Column<T> col(String name, Function<T, Object> value) {
        return new Column<>(name, value);
    }

    /** Loads rows now and reloads them whenever {@code topic} changes. */
    public ListTableModel<T> bind(EventBus events, Topic topic, Supplier<List<T>> source) {
        setRows(source.get());
        events.subscribe(topic, t -> SwingUtilities.invokeLater(() -> setRows(source.get())));
        return this;
    }

    public void setRows(List<T> newRows) {
        rows = new ArrayList<>(newRows);
        fireTableDataChanged();
    }

    public T getRow(int index) { return rows.get(index); }

    @Override public int getRowCount() { return rows.size(); }
    @Override public int getColumnCount() { return columns.size(); }
    @Override public String getColumnName(int column) { return columns.get(column).name(); }

    @Override
    public Object getValueAt(int rowIndex, int columnIndex) {
        return columns.get(columnIndex).value().apply(rows.get(rowIndex));
    }
}
