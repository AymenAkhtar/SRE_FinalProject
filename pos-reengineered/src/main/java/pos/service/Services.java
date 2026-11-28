package pos.service;

import java.time.Clock;
import java.util.List;

import pos.config.AppConfig;
import pos.repository.TransactionRunner;
import pos.repository.Repositories;
import pos.service.event.EventBus;
import pos.service.rules.FirstPurchaseRule;
import pos.service.rules.MemberOnlyRule;
import pos.service.rules.SubsequentPurchaseRule;

/**
 * Service layer facade: builds every service from a set of repositories.
 * The UI only ever talks to these services (never to repositories).
 */
public record Services(
        AuthService auth,
        CategoryService categories,
        ProductService products,
        InventoryService inventory,
        MemberService members,
        DiscountService discounts,
        CheckoutService checkout,
        ReportService reports,
        ReceiptFormatter receipts,
        EventBus events) {

    public static Services create(Repositories repos, TransactionRunner tx, AppConfig config, Clock clock) {
        EventBus events = new EventBus();
        LoyaltyPolicy loyalty = LoyaltyPolicy.from(config);

        MemberService members = new MemberService(repos.members(), events);
        DiscountService discounts = new DiscountService(repos.discounts(), List.of(
                new MemberOnlyRule(),
                new FirstPurchaseRule(config.get("discount.firstPurchaseCode")),
                new SubsequentPurchaseRule(config.get("discount.subsequentPurchaseCode"))),
                clock, events);

        return new Services(
                new AuthService(repos.storeKeepers(), new PasswordHasher()),
                new CategoryService(repos.categories(), events),
                new ProductService(repos.products(), repos.categories(), events),
                new InventoryService(repos.products(), repos.vendors(), tx, events),
                members,
                discounts,
                new CheckoutService(repos.products(), repos.members(), repos.transactions(), members,
                        discounts, loyalty, tx, events, clock),
                new ReportService(repos.transactions(), repos.products()),
                new ReceiptFormatter(loyalty),
                events);
    }
}
