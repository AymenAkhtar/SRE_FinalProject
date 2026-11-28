package pos.repository.memory;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;

import pos.domain.Category;
import pos.domain.Discount;
import pos.domain.Member;
import pos.domain.Product;
import pos.domain.StoreKeeper;
import pos.domain.Transaction;
import pos.domain.Vendor;
import pos.repository.CategoryRepository;
import pos.repository.DiscountRepository;
import pos.repository.MemberRepository;
import pos.repository.ProductRepository;
import pos.repository.Repositories;
import pos.repository.StoreKeeperRepository;
import pos.repository.TransactionRepository;
import pos.repository.VendorRepository;
import pos.repository.TransactionRunner;

/**
 * In-memory repositories: let the service layer be unit-tested without a
 * database or files (legacy tests had to read and rewrite real .dat files).
 */
public final class InMemoryRepositories {
    private InMemoryRepositories() {}

    public static Repositories create() {
        return new Repositories(new Categories(), new Products(), new Members(), new Discounts(),
                new Transactions(), new Vendors(), new StoreKeepers());
    }

    /** No-op unit of work for tests. */
    public static final TransactionRunner NO_TRANSACTION = new TransactionRunner() {
        @Override
        public <T> T inTransaction(Supplier<T> work) { return work.get(); }
    };

    public static final class Categories implements CategoryRepository {
        private final Map<String, Category> data = new LinkedHashMap<>();
        public List<Category> findAll() { return new ArrayList<>(data.values()); }
        public Optional<Category> findById(String id) { return Optional.ofNullable(data.get(id.toUpperCase())); }
        public void insert(Category c) { data.put(c.getId(), c); }
    }

    public static final class Products implements ProductRepository {
        private final Map<String, Product> data = new LinkedHashMap<>();
        public List<Product> findAll() { return new ArrayList<>(data.values()); }
        public Optional<Product> findById(String id) { return Optional.ofNullable(data.get(id.toUpperCase())); }
        public Optional<Product> findByBarcode(int barcode) {
            return data.values().stream().filter(p -> p.getBarcode() == barcode).findFirst();
        }
        public int maxSequence(String categoryId) {
            return data.values().stream().filter(p -> p.getCategoryId().equals(categoryId))
                    .mapToInt(p -> Integer.parseInt(p.getId().substring(p.getId().indexOf('/') + 1)))
                    .max().orElse(0);
        }
        public void insert(Product p) { data.put(p.getId(), p); }
        public void updateQuantity(Product p) { data.put(p.getId(), p); }
    }

    public static final class Members implements MemberRepository {
        private final Map<String, Member> data = new LinkedHashMap<>();
        public List<Member> findAll() { return new ArrayList<>(data.values()); }
        public Optional<Member> findById(String id) { return Optional.ofNullable(data.get(id)); }
        public void insert(Member m) { data.put(m.getId(), m); }
        public void update(Member m) { data.put(m.getId(), m); }
    }

    public static final class Discounts implements DiscountRepository {
        private final Map<String, Discount> data = new LinkedHashMap<>();
        public List<Discount> findAll() { return new ArrayList<>(data.values()); }
        public Optional<Discount> findByCode(String code) { return Optional.ofNullable(data.get(code.toUpperCase())); }
        public void insert(Discount d) { data.put(d.getCode(), d); }
    }

    public static final class Transactions implements TransactionRepository {
        private final List<Transaction> data = new ArrayList<>();
        public List<Transaction> findAll() { return new ArrayList<>(data); }
        public Transaction insert(Transaction t) {
            Transaction saved = t.withId(data.size() + 1);
            data.add(saved);
            return saved;
        }
    }

    public static final class Vendors implements VendorRepository {
        private final Map<String, List<Vendor>> data = new LinkedHashMap<>();
        public void add(String categoryId, Vendor v) { data.computeIfAbsent(categoryId, k -> new ArrayList<>()).add(v); }
        public List<Vendor> findByCategory(String categoryId) { return data.getOrDefault(categoryId, List.of()); }
    }

    public static final class StoreKeepers implements StoreKeeperRepository {
        private final Map<String, StoreKeeper> data = new LinkedHashMap<>();
        public void add(StoreKeeper s) { data.put(s.username(), s); }
        public Optional<StoreKeeper> findByUsername(String u) { return Optional.ofNullable(data.get(u)); }
    }
}
