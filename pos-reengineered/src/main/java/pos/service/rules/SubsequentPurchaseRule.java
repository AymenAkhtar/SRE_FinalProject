package pos.service.rules;

import pos.domain.Customer;
import pos.domain.Discount;
import pos.domain.Member;

/** The "subsequent purchase" discount only applies to members who have bought before. */
public final class SubsequentPurchaseRule implements DiscountEligibilityRule {
    private final String code;

    public SubsequentPurchaseRule(String code) {
        this.code = code.toUpperCase();
    }

    @Override
    public boolean permits(Discount discount, Customer customer) {
        if (!discount.getCode().equals(code)) return true;
        return customer instanceof Member m && m.hasPurchased();
    }
}
