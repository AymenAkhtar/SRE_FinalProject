package pos.service.rules;

import pos.domain.Customer;
import pos.domain.Discount;

/** Member-only discounts are not given to public customers. */
public final class MemberOnlyRule implements DiscountEligibilityRule {
    @Override
    public boolean permits(Discount discount, Customer customer) {
        return !discount.isMemberOnly() || customer.isMember();
    }
}
