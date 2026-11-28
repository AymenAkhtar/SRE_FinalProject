package pos.service.rules;

import pos.domain.Customer;
import pos.domain.Discount;

/**
 * Strategy pattern for discount eligibility. A discount can be applied to a
 * customer only if every configured rule permits it.
 *
 * Legacy: DiscountManager.getMaxDiscount() contained one long lambda with
 * instanceof checks, a cast, the magic value -1 and hard-coded strings
 * "MEMBER_FIRST"/"MEMBER_SUBSEQ". Each condition is now a separate rule.
 */
@FunctionalInterface
public interface DiscountEligibilityRule {
    boolean permits(Discount discount, Customer customer);
}
