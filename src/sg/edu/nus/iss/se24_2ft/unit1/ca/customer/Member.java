package sg.edu.nus.iss.se24_2ft.unit1.ca.customer.member;

import sg.edu.nus.iss.se24_2ft.unit1.ca.customer.Customer;

import java.util.Arrays;
import java.util.stream.Collectors;

/**
 * @author: Tran Ngoc Hieu
 * A-R3: the sentinel value loyaltyPoint = -1 ("never purchased") is replaced
 * by an explicit hasPurchased flag. Points are now always >= 0.
 */
public class Member implements Customer {
    /** Value used only in the legacy Members.dat file for "never purchased". */
    /*package*/ static final int LEGACY_NO_PURCHASE = -1;

    private String id, requestedId, name;
    private int loyaltyPoint;
    private boolean hasPurchased;

    public Member(String requestedId, String name) {
        id = null;
        this.requestedId = (requestedId != null ? requestedId.trim() : null);
        this.name = (name != null ? name.trim() : null);
        loyaltyPoint = 0;
        hasPurchased = false;
    }

    public String getId() { return id; }
    public String getRequestedId() { return requestedId; }
    public String getName() { return name; }

    /** True once the member has made at least one purchase. */
    public boolean hasPurchased() { return hasPurchased; }

    /** Current points, never negative. */
    public int getPoints() { return loyaltyPoint; }

    /**
     * Kept for existing callers (checkout, discounts) that still test for -1.
     * New code should use hasPurchased() and getPoints().
     */
    @Deprecated
    public int getLoyaltyPoint() {
        return hasPurchased ? loyaltyPoint : LEGACY_NO_PURCHASE;
    }

    /** File format is unchanged: -1 is written only at the file boundary. */
    @Override
    public String toString() {
        return Arrays.asList(name, id, getLoyaltyPoint()).stream()
                .map(Object::toString)
                .collect(Collectors.joining(","));
    }

    //setters
    /*package*/ void setId() { id = requestedId; }

    /** Reads the legacy value: a negative number means "never purchased". */
    /*package*/ void setLoyaltyPoint(int legacyValue) {
        if (legacyValue < 0) {
            hasPurchased = false;
            loyaltyPoint = 0;
        } else {
            hasPurchased = true;
            loyaltyPoint = legacyValue;
        }
    }

    /*package*/ void addLoyaltyPoint(int points) {
        hasPurchased = true;
        loyaltyPoint += points;
    }

    /** Removes at most the current points and returns how many were removed. */
    /*package*/ int removeLoyaltyPoint(int points) {
        if (!hasPurchased) return 0;
        int removed = Math.min(points, loyaltyPoint);
        loyaltyPoint -= removed;
        return removed;
    }
}
