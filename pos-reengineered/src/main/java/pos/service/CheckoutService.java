package pos.service;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import pos.domain.Customer;
import pos.domain.Discount;
import pos.domain.Member;
import pos.domain.Money;
import pos.domain.Product;
import pos.domain.Transaction;
import pos.domain.TransactionItem;
import pos.repository.TransactionRunner;
import pos.repository.MemberRepository;
import pos.repository.ProductRepository;
import pos.repository.TransactionRepository;
import pos.service.event.EventBus;
import pos.service.event.Topic;

/**
 * The checkout use case: build a cart, quote the payment, and complete the sale.
 *
 * Refactoring (Extract Class + Move Method): this logic was spread over
 * CheckoutPanel (customer lookup, understock alert), ConfirmPaymentDialog
 * (max redeem points, payment validation), Transaction (discount/balance maths)
 * and TransactionManager.addTransaction (points, stock, saving).
 */
public class CheckoutService {
    private final ProductRepository products;
    private final MemberRepository members;
    private final TransactionRepository transactions;
    private final MemberService memberService;
    private final DiscountService discountService;
    private final LoyaltyPolicy loyalty;
    private final TransactionRunner tx;
    private final EventBus events;
    private final Clock clock;

    public CheckoutService(ProductRepository products, MemberRepository members,
                           TransactionRepository transactions, MemberService memberService,
                           DiscountService discountService, LoyaltyPolicy loyalty,
                           TransactionRunner tx, EventBus events, Clock clock) {
        this.products = products;
        this.members = members;
        this.transactions = transactions;
        this.memberService = memberService;
        this.discountService = discountService;
        this.loyalty = loyalty;
        this.tx = tx;
        this.events = events;
        this.clock = clock;
    }

    public LoyaltyPolicy loyaltyPolicy() { return loyalty; }

    public Cart newCart() {
        return new Cart();
    }

    public void addItem(Cart cart, String productId, int quantity) {
        if (productId == null || productId.isBlank())
            throw new ValidationException("Product ID is empty");
        Product product = products.findById(productId.trim().toUpperCase())
                .orElseThrow(() -> new ValidationException("Product ID is not valid"));
        cart.add(product, quantity);
    }

    /** Blank = public customer. */
    public void setCustomer(Cart cart, String memberId) {
        cart.setCustomer(memberService.resolveCustomer(memberId));
    }

    /** Calculates every figure shown in the payment dialog and validates the inputs. */
    public PaymentSummary quote(Cart cart, int redeemPoints, BigDecimal payment) {
        Customer customer = cart.getCustomer();
        Discount discount = discountService.bestDiscountFor(customer).orElse(null);

        BigDecimal subtotal = cart.subtotal();
        BigDecimal discountAmount = discount == null ? Money.ZERO : discount.amountOf(subtotal);
        BigDecimal total = Money.of(subtotal.subtract(discountAmount));

        int memberPoints = customer instanceof Member m ? m.getLoyaltyPoints() : 0;
        int maxRedeem = loyalty.maxRedeemable(memberPoints, total);

        if (redeemPoints < 0 || redeemPoints > maxRedeem)
            throw new ValidationException("Redeem points out of range (0 - " + maxRedeem + ")");
        if (payment == null || payment.signum() < 0)
            throw new ValidationException("Value cannot be negative.");
        if (payment.stripTrailingZeros().scale() > 2)
            throw new ValidationException("Value cannot be in more than 2 decimal places.");

        return new PaymentSummary(subtotal, discount, discountAmount, total, redeemPoints,
                loyalty.valueOf(redeemPoints), Money.of(payment), maxRedeem);
    }

    /** Completes the sale atomically: points, stock and the transaction record. */
    public CheckoutResult checkout(Cart cart, int redeemPoints, BigDecimal payment) {
        if (cart.isEmpty()) throw new ValidationException("Cart is empty");
        PaymentSummary summary = quote(cart, redeemPoints, payment);
        if (!summary.isFullyPaid()) throw new ValidationException("Insufficient Amount");

        Customer customer = cart.getCustomer();
        int earned = customer.isMember() ? loyalty.pointsEarned(summary.subtotal()) : 0;

        CheckoutResult result = tx.inTransaction(() -> {
            Integer pointBalance = null;
            if (customer instanceof Member cartMember) {
                Member member = members.findById(cartMember.getId())
                        .orElseThrow(() -> new ValidationException("Member is not valid"));
                member.redeemPoints(summary.redeemPoints());
                member.recordPurchase(earned);
                members.update(member);
                pointBalance = member.getLoyaltyPoints();
            }

            List<TransactionItem> items = new ArrayList<>();
            List<Product> understocked = new ArrayList<>();
            for (Cart.Line line : cart.getLines()) {
                Product product = products.findById(line.product().getId())
                        .orElseThrow(() -> new ValidationException("No such product."));
                product.deductStock(line.quantity());
                products.updateQuantity(product);
                items.add(new TransactionItem(product.getId(), line.quantity(), product.getPrice()));
                if (product.isUnderstock()) understocked.add(product);
            }

            Discount d = summary.discount();
            Transaction saved = transactions.insert(new Transaction(null, customer.getId(), LocalDate.now(clock),
                    items, d == null ? null : d.getCode(), summary.discountPercent(), summary.subtotal(),
                    summary.discountAmount(), summary.redeemPoints(), summary.redeemValue(), summary.payment(),
                    summary.change(), earned));
            return new CheckoutResult(saved, summary, cart.getLines(), pointBalance, understocked);
        });

        events.publish(Topic.PRODUCT);
        events.publish(Topic.MEMBER);
        events.publish(Topic.TRANSACTION);
        return result;
    }
}
