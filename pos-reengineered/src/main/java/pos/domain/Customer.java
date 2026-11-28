package pos.domain;

/** Anyone who can buy: a registered {@link Member} or the {@link PublicCustomer}. */
public interface Customer {
    String getId();

    default boolean isMember() { return false; }
}
