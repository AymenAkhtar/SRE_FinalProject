package pos.domain;

import java.util.Objects;

/**
 * Registered store member with loyalty points.
 *
 * Legacy data smell: loyaltyPoint == -1 was a magic value meaning
 * "has never purchased". It is replaced by an explicit flag
 * {@link #hasPurchased()} and points are always >= 0.
 */
public final class Member implements Customer {
    private final String id;
    private final String name;
    private int loyaltyPoints;
    private boolean hasPurchased;

    public Member(String id, String name, int loyaltyPoints, boolean hasPurchased) {
        this.id = Objects.requireNonNull(id).trim();
        this.name = name == null ? "" : name.trim();
        if (loyaltyPoints < 0) throw new IllegalArgumentException("Loyalty points cannot be negative");
        this.loyaltyPoints = loyaltyPoints;
        this.hasPurchased = hasPurchased;
    }

    /** A newly registered member: no points, no purchase yet. */
    public static Member newMember(String id, String name) {
        return new Member(id, name, 0, false);
    }

    @Override public String getId() { return id; }
    @Override public boolean isMember() { return true; }

    public String getName() { return name; }
    public int getLoyaltyPoints() { return loyaltyPoints; }
    public boolean hasPurchased() { return hasPurchased; }

    public void redeemPoints(int points) {
        if (points < 0) throw new IllegalArgumentException("Points cannot be negative");
        if (points > loyaltyPoints) throw new IllegalArgumentException("Loyalty Point is not enough");
        loyaltyPoints -= points;
    }

    /** Credits points earned by a purchase and marks the member as an existing customer. */
    public void recordPurchase(int earnedPoints) {
        if (earnedPoints < 0) throw new IllegalArgumentException("Points cannot be negative");
        loyaltyPoints += earnedPoints;
        hasPurchased = true;
    }

    @Override
    public boolean equals(Object o) { return o instanceof Member m && m.id.equals(id); }

    @Override
    public int hashCode() { return id.hashCode(); }
}
