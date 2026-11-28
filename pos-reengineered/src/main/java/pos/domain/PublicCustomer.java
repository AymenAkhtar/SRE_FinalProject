package pos.domain;

/** Walk-in, non-member customer (Singleton, as in the legacy system). */
public final class PublicCustomer implements Customer {
    public static final String ID = "PUBLIC";
    private static final PublicCustomer INSTANCE = new PublicCustomer();

    private PublicCustomer() {}

    public static PublicCustomer getInstance() { return INSTANCE; }

    @Override
    public String getId() { return ID; }
}
