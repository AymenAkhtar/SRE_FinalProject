package pos.repository.jdbc;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import pos.domain.Category;
import pos.domain.Discount;
import pos.domain.Member;
import pos.domain.Money;
import pos.domain.Product;
import pos.domain.PublicCustomer;
import pos.domain.StoreKeeper;
import pos.domain.Transaction;
import pos.domain.TransactionItem;
import pos.domain.Vendor;
import pos.repository.CategoryRepository;
import pos.repository.DataAccessException;
import pos.repository.DiscountRepository;
import pos.repository.MemberRepository;
import pos.repository.ProductRepository;
import pos.repository.Repositories;
import pos.repository.StoreKeeperRepository;
import pos.repository.TransactionRepository;
import pos.repository.VendorRepository;

/**
 * JDBC (SQLite) implementations of all repository interfaces.
 * Replaces the load()/store() CSV code that was copy-pasted into every legacy *Manager.
 *
 * Works against the normalised schema from Data Restructuring (database/schema.sql,
 * filled by database/migrate.py). Table and column names here must match that file.
 */
public final class JdbcRepositories {
    private JdbcRepositories() {}

    public static Repositories create(Connection c) {
        return new Repositories(new Categories(c), new Products(c), new Members(c), new Discounts(c),
                new Transactions(c), new Vendors(c), new StoreKeepers(c));
    }

    static BigDecimal decimal(ResultSet rs, String column) throws SQLException {
        String value = rs.getString(column);
        return value == null ? BigDecimal.ZERO : new BigDecimal(value);
    }

    static LocalDate date(ResultSet rs, String column) throws SQLException {
        String value = rs.getString(column);
        return value == null ? null : LocalDate.parse(value);
    }

    // ------------------------------------------------------------------
    static final class Categories extends JdbcSupport implements CategoryRepository {
        Categories(Connection c) { super(c); }

        private static Category map(ResultSet rs) throws SQLException {
            return new Category(rs.getString("code"), rs.getString("name"));
        }

        public List<Category> findAll() { return query("SELECT * FROM category ORDER BY code", Categories::map); }

        public Optional<Category> findById(String id) {
            return queryOne("SELECT * FROM category WHERE code = ?", Categories::map, id.toUpperCase());
        }

        public void insert(Category c) { update("INSERT INTO category(code, name) VALUES (?, ?)", c.getId(), c.getName()); }
    }

    // ------------------------------------------------------------------
    static final class Products extends JdbcSupport implements ProductRepository {
        /** Sequence number after the slash in a product ID, e.g. CLO/12 -> 12. */
        private static final String SEQ = "CAST(substr(product_id, instr(product_id, '/') + 1) AS INTEGER)";

        Products(Connection c) { super(c); }

        private static Product map(ResultSet rs) throws SQLException {
            return new Product(rs.getString("product_id"), rs.getString("category_code"), rs.getString("name"),
                    rs.getString("description"), rs.getInt("quantity"), decimal(rs, "price"),
                    Integer.parseInt(rs.getString("barcode").trim()), rs.getInt("reorder_threshold"),
                    rs.getInt("reorder_quantity"));
        }

        public List<Product> findAll() {
            return query("SELECT * FROM product ORDER BY category_code, " + SEQ, Products::map);
        }

        public Optional<Product> findById(String id) {
            return queryOne("SELECT * FROM product WHERE product_id = ?", Products::map, id.toUpperCase());
        }

        public Optional<Product> findByBarcode(int barcode) {
            return queryOne("SELECT * FROM product WHERE barcode = ?", Products::map, String.valueOf(barcode));
        }

        public int maxSequence(String categoryId) {
            return queryOne("SELECT COALESCE(MAX(" + SEQ + "), 0) AS m FROM product WHERE category_code = ?",
                    rs -> rs.getInt("m"), categoryId).orElse(0);
        }

        public void insert(Product p) {
            update("INSERT INTO product (product_id, category_code, name, description, quantity, price, barcode,"
                            + " reorder_threshold, reorder_quantity) VALUES (?,?,?,?,?,?,?,?,?)",
                    p.getId(), p.getCategoryId(), p.getName(), p.getDescription(), p.getQuantity(),
                    p.getPrice().toPlainString(), String.valueOf(p.getBarcode()), p.getReorderThreshold(),
                    p.getOrderQuantity());
        }

        public void updateQuantity(Product p) {
            update("UPDATE product SET quantity = ? WHERE product_id = ?", p.getQuantity(), p.getId());
        }
    }

    // ------------------------------------------------------------------
    static final class Members extends JdbcSupport implements MemberRepository {
        Members(Connection c) { super(c); }

        private static Member map(ResultSet rs) throws SQLException {
            return new Member(rs.getString("member_id"), rs.getString("name"),
                    rs.getInt("loyalty_points"), rs.getInt("has_purchased") == 1);
        }

        public List<Member> findAll() { return query("SELECT * FROM member ORDER BY member_id", Members::map); }

        public Optional<Member> findById(String id) {
            return queryOne("SELECT * FROM member WHERE member_id = ?", Members::map, id);
        }

        public void insert(Member m) {
            update("INSERT INTO member (member_id, name, loyalty_points, has_purchased) VALUES (?,?,?,?)",
                    m.getId(), m.getName(), m.getLoyaltyPoints(), m.hasPurchased() ? 1 : 0);
        }

        public void update(Member m) {
            update("UPDATE member SET loyalty_points = ?, has_purchased = ? WHERE member_id = ?",
                    m.getLoyaltyPoints(), m.hasPurchased() ? 1 : 0, m.getId());
        }
    }

    // ------------------------------------------------------------------
    static final class Discounts extends JdbcSupport implements DiscountRepository {
        Discounts(Connection c) { super(c); }

        private static Discount map(ResultSet rs) throws SQLException {
            int period = rs.getInt("period_days");
            Integer periodDays = rs.wasNull() ? null : period;
            return new Discount(rs.getString("code"), rs.getString("description"), date(rs, "start_date"),
                    periodDays, decimal(rs, "percent"),
                    "MEMBER".equals(rs.getString("audience")) ? Discount.Audience.MEMBERS_ONLY
                                                              : Discount.Audience.ALL_CUSTOMERS);
        }

        public List<Discount> findAll() { return query("SELECT * FROM discount ORDER BY rowid", Discounts::map); }

        public Optional<Discount> findByCode(String code) {
            return queryOne("SELECT * FROM discount WHERE code = ?", Discounts::map, code.toUpperCase());
        }

        public void insert(Discount d) {
            update("INSERT INTO discount (code, description, start_date, period_days, percent, audience)"
                            + " VALUES (?,?,?,?,?,?)", d.getCode(), d.getDescription(),
                    d.getStartDate() == null ? null : d.getStartDate().toString(), d.getPeriodDays(),
                    d.getPercent().stripTrailingZeros().toPlainString(), d.isMemberOnly() ? "MEMBER" : "ALL");
        }
    }

    // ------------------------------------------------------------------
    /**
     * The schema keeps the sale header (id, member, date) and its items with the unit price.
     * Discount, payment and points are calculated by CheckoutService and shown on the receipt;
     * when an old sale is read back its subtotal is recalculated from the items.
     */
    static final class Transactions extends JdbcSupport implements TransactionRepository {
        Transactions(Connection c) { super(c); }

        public List<Transaction> findAll() {
            return query("SELECT * FROM sales_transaction ORDER BY transaction_id", rs -> {
                int id = rs.getInt("transaction_id");
                String member = rs.getString("member_id");
                return new Object[] {id, member == null ? PublicCustomer.ID : member, date(rs, "sale_date")};
            }).stream().map(h -> {
                int id = (Integer) h[0];
                List<TransactionItem> items = itemsOf(id);
                BigDecimal subtotal = items.stream().map(TransactionItem::lineTotal).reduce(Money.ZERO, BigDecimal::add);
                return new Transaction(id, (String) h[1], (LocalDate) h[2], items, null, BigDecimal.ZERO,
                        subtotal, Money.ZERO, 0, Money.ZERO, Money.ZERO, Money.ZERO, 0);
            }).toList();
        }

        private List<TransactionItem> itemsOf(int transactionId) {
            return query("SELECT * FROM transaction_item WHERE transaction_id = ? ORDER BY product_id",
                    rs -> new TransactionItem(rs.getString("product_id"), rs.getInt("quantity"),
                            decimal(rs, "unit_price")), transactionId);
        }

        public Transaction insert(Transaction t) {
            String memberId = PublicCustomer.ID.equals(t.customerId()) ? null : t.customerId();
            update("INSERT INTO sales_transaction (member_id, sale_date) VALUES (?, ?)", memberId, t.date().toString());
            int id = queryOne("SELECT last_insert_rowid() AS id", rs -> rs.getInt("id"))
                    .orElseThrow(() -> new DataAccessException("No generated id", null));
            for (TransactionItem item : t.items()) {
                update("INSERT INTO transaction_item (transaction_id, product_id, quantity, unit_price)"
                        + " VALUES (?,?,?,?)", id, item.productId(), item.quantity(), item.unitPrice().toPlainString());
            }
            return t.withId(id);
        }
    }

    // ------------------------------------------------------------------
    static final class Vendors extends JdbcSupport implements VendorRepository {
        Vendors(Connection c) { super(c); }

        public List<Vendor> findByCategory(String categoryId) {
            return query("SELECT v.name, v.description FROM vendor v"
                            + " JOIN category_vendor cv ON cv.vendor_id = v.vendor_id"
                            + " WHERE cv.category_code = ? ORDER BY cv.preference",
                    rs -> new Vendor(rs.getString("name"), rs.getString("description")), categoryId.toUpperCase());
        }
    }

    // ------------------------------------------------------------------
    static final class StoreKeepers extends JdbcSupport implements StoreKeeperRepository {
        StoreKeepers(Connection c) { super(c); }

        public Optional<StoreKeeper> findByUsername(String username) {
            return queryOne("SELECT * FROM store_keeper WHERE username = ?",
                    rs -> new StoreKeeper(rs.getString("username"), rs.getString("password_hash")), username);
        }
    }
}
