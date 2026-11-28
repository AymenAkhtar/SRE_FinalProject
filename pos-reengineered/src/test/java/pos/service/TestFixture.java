package pos.service;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Properties;

import pos.config.AppConfig;
import pos.domain.Category;
import pos.domain.Discount;
import pos.domain.Member;
import pos.domain.Product;
import pos.domain.StoreKeeper;
import pos.domain.Transaction;
import pos.domain.TransactionItem;
import pos.domain.Vendor;
import pos.repository.Repositories;
import pos.repository.memory.InMemoryRepositories;

/**
 * Builds the service layer on in-memory repositories loaded with the same
 * sample data as the legacy data-sample/*.dat files, at a fixed date.
 */
final class TestFixture {
    static final LocalDate TODAY = LocalDate.of(2026, 11, 28);

    final Repositories repos = InMemoryRepositories.create();
    final Services services;

    TestFixture() { this(TODAY); }

    TestFixture(LocalDate today) {
        loadLegacySampleData();
        Clock clock = Clock.fixed(today.atStartOfDay(ZoneId.systemDefault()).toInstant(), ZoneId.systemDefault());
        services = Services.create(repos, InMemoryRepositories.NO_TRANSACTION, config(), clock);
    }

    static AppConfig config() {
        Properties p = new Properties();
        p.setProperty("loyalty.redeemValuePerPoint", "5");
        p.setProperty("loyalty.dollarsPerEarnedPoint", "10");
        p.setProperty("discount.firstPurchaseCode", "MEMBER_FIRST");
        p.setProperty("discount.subsequentPurchaseCode", "MEMBER_SUBSEQ");
        return AppConfig.of(p);
    }

    Product product(String id) { return repos.products().findById(id).orElseThrow(); }
    Member member(String id) { return repos.members().findById(id).orElseThrow(); }

    private void loadLegacySampleData() {
        for (String[] c : new String[][] {{"CLO", "Clothing"}, {"DIA", "Diary"}, {"MUG", "Mugs"},
                {"SNA", "Snacks"}, {"STA", "Stationery"}}) {
            repos.categories().insert(new Category(c[0], c[1]));
        }
        addProduct("CLO/1", "Centenary Jumper", "A really nice momento", 315, "21.45", 1234, 10, 100);
        addProduct("CLO/2", "NUS T-shirt", "A really cool t-shirt", 400, "12.50", 1235, 10, 100);
        addProduct("MUG/1", "Centenary Mug", "A really nice mug this time", 525, "10.25", 9876, 25, 150);
        addProduct("SNA/1", "Potato Chips", "A really tasty packet of chips", 99, "2.00", 4123, 10, 100);
        addProduct("SNA/2", "Mints", "A really refreshing box of mints", 77, "1.00", 4124, 10, 100);
        addProduct("STA/2", "NUS Notepad", "Great notepad for those lectures", 1000, "3.15", 6789, 25, 75);

        repos.members().insert(new Member("F42563743156", "Yan Martel", 150, true));
        repos.members().insert(new Member("R64565FG4", "Ang Lee", 0, false));   // legacy -1
        repos.members().insert(new Member("ISSAS", "Ashok Swarnalatha", 9999, true));

        repos.discounts().insert(new Discount("MEMBER_FIRST", "First purchase by member", null, null,
                new BigDecimal("20"), Discount.Audience.MEMBERS_ONLY));
        repos.discounts().insert(new Discount("MEMBER_SUBSEQ", "Subsequent purchase by member", null, null,
                new BigDecimal("10"), Discount.Audience.MEMBERS_ONLY));
        repos.discounts().insert(new Discount("CENTENARY", "Centenary Celebration in 2014",
                LocalDate.of(2014, 1, 1), 365, new BigDecimal("15"), Discount.Audience.ALL_CUSTOMERS));
        repos.discounts().insert(new Discount("PRESIDENT_BDAY", "University President's birthday",
                LocalDate.of(2014, 2, 1), 7, new BigDecimal("20"), Discount.Audience.ALL_CUSTOMERS));
        repos.discounts().insert(new Discount("ORIENTATION_DAY", "Orientation Day",
                LocalDate.of(2014, 2, 2), 3, new BigDecimal("50"), Discount.Audience.ALL_CUSTOMERS));

        ((InMemoryRepositories.Vendors) repos.vendors()).add("CLO", new Vendor("Nancy's Gifts", "Gifts"));
        ((InMemoryRepositories.StoreKeepers) repos.storeKeepers())
                .add(new StoreKeeper("Stacy", new PasswordHasher().hash("Dean56s")));

        repos.transactions().insert(sale("F42563743156", LocalDate.of(2013, 9, 28), "CLO/1", 2));
        repos.transactions().insert(sale("PUBLIC", LocalDate.of(2013, 9, 29), "STA/2", 1));
        repos.transactions().insert(sale("R64565FG4", LocalDate.of(2013, 9, 30), "STA/2", 2));
    }

    private void addProduct(String id, String name, String desc, int qty, String price, int barcode,
                            int threshold, int orderQty) {
        repos.products().insert(new Product(id, id.substring(0, 3), name, desc, qty, new BigDecimal(price),
                barcode, threshold, orderQty));
    }

    private static Transaction sale(String customer, LocalDate date, String productId, int qty) {
        BigDecimal zero = BigDecimal.ZERO;
        return new Transaction(null, customer, date, List.of(new TransactionItem(productId, qty, zero)),
                null, zero, zero, zero, 0, zero, zero, zero, 0);
    }
}
