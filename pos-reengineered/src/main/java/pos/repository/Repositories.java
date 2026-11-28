package pos.repository;

/**
 * Bundle of all repositories (one per aggregate). The composition root picks
 * the implementation: JDBC for the application, in-memory for unit tests.
 */
public record Repositories(
        CategoryRepository categories,
        ProductRepository products,
        MemberRepository members,
        DiscountRepository discounts,
        TransactionRepository transactions,
        VendorRepository vendors,
        StoreKeeperRepository storeKeepers) {}
