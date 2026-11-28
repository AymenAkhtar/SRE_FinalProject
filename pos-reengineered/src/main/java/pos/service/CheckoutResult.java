package pos.service;

import java.util.List;

import pos.domain.Product;
import pos.domain.Transaction;

/** Outcome of a completed checkout, used for the receipt and the understock alert. */
public record CheckoutResult(
        Transaction transaction,
        PaymentSummary summary,
        List<Cart.Line> lines,
        Integer memberPointBalance,          // null for public customers
        List<Product> understockedProducts) {}
