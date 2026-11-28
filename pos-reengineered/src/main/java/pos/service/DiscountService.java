package pos.service;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

import pos.domain.Customer;
import pos.domain.Discount;
import pos.repository.DiscountRepository;
import pos.service.event.EventBus;
import pos.service.event.Topic;
import pos.service.rules.DiscountEligibilityRule;

/** Discount maintenance and selection of the best discount (legacy: DiscountManager). */
public class DiscountService {
    private final DiscountRepository discounts;
    private final List<DiscountEligibilityRule> rules;
    private final Clock clock;
    private final EventBus events;

    public DiscountService(DiscountRepository discounts, List<DiscountEligibilityRule> rules,
                           Clock clock, EventBus events) {
        this.discounts = discounts;
        this.rules = List.copyOf(rules);
        this.clock = clock;
        this.events = events;
    }

    public List<Discount> listDiscounts() {
        return discounts.findAll();
    }

    /**
     * Highest-percentage discount that is currently available and that every
     * eligibility rule permits for this customer. Empty if none applies.
     */
    public Optional<Discount> bestDiscountFor(Customer customer) {
        LocalDate today = LocalDate.now(clock);
        return discounts.findAll().stream()
                .filter(d -> d.isAvailableOn(today))
                .filter(d -> rules.stream().allMatch(r -> r.permits(d, customer)))
                .max(Comparator.comparing(Discount::getPercent));
    }

    public Discount addDiscount(String code, String description, LocalDate start, Integer periodDays,
                                BigDecimal percent, Discount.Audience audience) {
        if (code == null || code.isBlank())
            throw new ValidationException("Discount code is blank, please input again");
        if (discounts.findByCode(code.trim()).isPresent())
            throw new ValidationException("Discount code " + code.trim().toUpperCase() + " already existed");
        if (percent == null || percent.signum() <= 0 || percent.compareTo(BigDecimal.valueOf(100)) > 0)
            throw new ValidationException("Percent must be between 0 and 100");
        if (periodDays != null && periodDays <= 0)
            throw new ValidationException("The period input is not valid");

        Discount discount = new Discount(code, description, start, periodDays, percent, audience);
        discounts.insert(discount);
        events.publish(Topic.DISCOUNT);
        return discount;
    }
}
