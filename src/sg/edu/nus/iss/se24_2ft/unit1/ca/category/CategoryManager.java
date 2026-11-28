package sg.edu.nus.iss.se24_2ft.unit1.ca.category;

import sg.edu.nus.iss.se24_2ft.unit1.ca.util.CsvFileStore;

import javax.swing.table.AbstractTableModel;
import javax.swing.table.TableModel;
import java.util.*;

/**
 * Created by yangzai on 28/2/16.
 */
public class CategoryManager {
    private static final String[] COLUMN_NAMES = {"ID", "Name"};
    private final CsvFileStore fileStore;
    private Map<String, Category> categoryMap;
    private List<Category> categoryList;

    private AbstractTableModel tableModel;

    public CategoryManager(String filename) {
        tableModel = null;

        this.fileStore = new CsvFileStore(filename);
        categoryMap = new HashMap<>();
        categoryList = new ArrayList<>();

        load();
    }

    private void load() {
        fileStore.readAll().forEach(a -> {
            String id = a[0], name = a[1];
            Category category = new Category(id, name);

            String requestedId = category.getRequestedId();
            if (categoryMap.containsKey(requestedId)) return;
            if (requestedId.length() != 3) return;

            category.setId();

            categoryMap.put(requestedId, category);
            categoryList.add(category);
        });
    }

    public Category getCategory(String id) {
        return categoryMap.get(id.toUpperCase());
    }

    public List<Category> getCategoryList() {
        return categoryList;
    }

    public void addCategory(Category category) {
//        //null implies success, not null implies collision
//        return categoryMap.putIfAbsent(category.getId(), category) == null;

        String categoryId = category.getRequestedId();
        //Check if categoryId is empty
        if (categoryId == null || categoryId.isEmpty())
                throw new IllegalArgumentException("Category ID is blank, please input again");
        if (categoryMap.get(categoryId) != null)
                        throw new IllegalArgumentException("Category " + categoryId + " already existed. Please input again");
        if (categoryId.length() != 3)
            throw new IllegalArgumentException("Category ID must be three letter code");

        category.setId();
        categoryMap.put(categoryId, category);
        categoryList.add(category);

        int insertedRowIndex = categoryList.size() - 1;
        if (tableModel != null)
            tableModel.fireTableRowsInserted(insertedRowIndex, insertedRowIndex);

        store();
    }

    public TableModel getTableModel() {
        if (tableModel != null) return tableModel;

        return tableModel = new AbstractTableModel() {
            @Override
            public String getColumnName(int column) {
                return COLUMN_NAMES[column];
            }

            @Override
            public int getRowCount() {
                return categoryList.size();
            }

            @Override
            public int getColumnCount() {
                return COLUMN_NAMES.length;
            }

            @Override
            public Object getValueAt(int rowIndex, int columnIndex) {
                Category category = categoryList.get(rowIndex);
                switch (columnIndex) {
                    case 0: return category.getId();
                    case 1: return category.getName();
                    default: return null;
                }
            }
        };
    }

    private void store() {
        fileStore.writeAll(categoryList.stream()
                .sorted(Comparator.comparing(Category::getId)));
    }
}
