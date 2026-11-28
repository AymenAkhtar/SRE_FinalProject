package pos.service;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.math.BigDecimal;

import org.junit.Before;
import org.junit.Test;

/**
 * Service-layer tests for the checkout use case.
 *
 * "Legacy:" comments give the value produced by running the ORIGINAL legacy
 * classes on the same sample data (characterisation tests), proving that the
 * reengineered system preserves functionality.
 */
public class CheckoutServiceTest {
    private TestFixture f;
    private CheckoutService checkout;

    @Before
    public void setUp() {
        f = new TestFixture();
        checkout = f.services.checkout();
    }

    private static BigDecimal money(String s) { return new BigDecimal(s); }

    @Test
    public void sameProductAddedTwiceIsMergedIntoOneLine() {
        Cart cart = checkout.newCart();
        checkout.addItem(cart, "clo/1", 1);   // lower-case accepted, as in legacy
        checkout.addItem(cart, "CLO/1", 2);
        assertEquals(1, cart.getLines().size());
        assertEquals(3, cart.getLines().get(0).quantity());
        assertEquals(money("64.35"), cart.subtotal());
    }

    @Test
    public void cannotAddMoreThanStock() {
        Cart cart = checkout.newCart();
        try {
            checkout.addItem(cart, "SNA/2", 78);  // only 77 in stock
            fail();
        } catch (ValidationException e) {
            assertEquals("Exceeded inventory quantity.", e.getMessage()); // Legacy: same message
        }
    }

    @Test(expected = ValidationException.class)
    public void unknownProductIsRejected() {
        checkout.addItem(checkout.newCart(), "XXX/9", 1);
    }

    @Test(expected = ValidationException.class)
    public void zeroQuantityIsRejected() {
        checkout.addItem(checkout.newCart(), "CLO/1", 0);
    }

    @Test(expected = ValidationException.class)
    public void unknownMemberIsRejected() {
        checkout.setCustomer(checkout.newCart(), "NOBODY");
    }

    @Test
    public void quoteForExistingMemberMatchesLegacy() {
        Cart cart = checkout.newCart();
        checkout.setCustomer(cart, "F42563743156");
        checkout.addItem(cart, "CLO/1", 2);
        checkout.addItem(cart, "MUG/1", 3);

        PaymentSummary s = checkout.quote(cart, 0, BigDecimal.ZERO);
        assertEquals(money("73.65"), s.subtotal());              // Legacy: 73.65
        assertEquals("MEMBER_SUBSEQ", s.discount().getCode());   // Legacy: MEMBER_SUBSEQ 10%
        assertEquals(money("7.37"), s.discountAmount());         // Legacy: 7.365000000000001 (double)
        assertEquals(money("66.28"), s.totalAfterDiscount());    // Legacy: 66.28500000000001
        assertEquals(13, s.maxRedeemablePoints());               // Legacy: 13
    }

    @Test
    public void redeemOutsideAllowedRangeIsRejected() {
        Cart cart = checkout.newCart();
        checkout.setCustomer(cart, "F42563743156");
        checkout.addItem(cart, "CLO/1", 1);                      // total 19.31 -> max 3 points
        try {
            checkout.quote(cart, 4, BigDecimal.ZERO);
            fail();
        } catch (ValidationException expected) { }
    }

    @Test(expected = ValidationException.class)
    public void publicCustomerCannotRedeemPoints() {
        Cart cart = checkout.newCart();
        checkout.addItem(cart, "CLO/1", 1);
        checkout.quote(cart, 1, money("100"));
    }

    @Test(expected = ValidationException.class)
    public void paymentWithThreeDecimalsIsRejected() {
        Cart cart = checkout.newCart();
        checkout.addItem(cart, "CLO/1", 1);
        checkout.quote(cart, 0, money("10.123"));
    }

    @Test(expected = ValidationException.class)
    public void negativePaymentIsRejected() {
        Cart cart = checkout.newCart();
        checkout.addItem(cart, "CLO/1", 1);
        checkout.quote(cart, 0, money("-1"));
    }

    @Test
    public void checkoutForExistingMemberUpdatesPointsStockAndHistory() {
        Cart cart = checkout.newCart();
        checkout.setCustomer(cart, "F42563743156");
        checkout.addItem(cart, "CLO/1", 2);
        checkout.addItem(cart, "MUG/1", 3);

        CheckoutResult r = checkout.checkout(cart, 13, money("1.28"));

        assertEquals(7, r.transaction().earnedPoints());          // Legacy: creditPoint=7
        assertEquals(144, f.member("F42563743156").getLoyaltyPoints()); // Legacy: 150 - 13 + 7 = 144
        assertEquals(313, f.product("CLO/1").getQuantity());     // Legacy: 313
        assertEquals(522, f.product("MUG/1").getQuantity());     // Legacy: 522
        assertEquals(Integer.valueOf(4), r.transaction().id());  // Legacy: txId=4
        assertEquals("F42563743156", r.transaction().customerId()); // Legacy BUG: rewritten as PUBLIC
        assertEquals(money("65.00"), r.summary().redeemValue());
        assertEquals(money("0.00"), r.summary().change());
        assertEquals(Integer.valueOf(144), r.memberPointBalance());
    }

    @Test
    public void firstPurchaseMemberGetsFirstPurchaseDiscountAndUnderstockAlert() {
        Cart cart = checkout.newCart();
        checkout.setCustomer(cart, "R64565FG4");
        checkout.addItem(cart, "SNA/1", 95);

        CheckoutResult r = checkout.checkout(cart, 0, money("200"));

        assertEquals("MEMBER_FIRST", r.summary().discount().getCode()); // Legacy: MEMBER_FIRST 20%
        assertEquals(money("190.00"), r.summary().subtotal());          // Legacy: 190.0
        assertEquals(money("152.00"), r.summary().totalAfterDiscount()); // Legacy: 152.0
        assertEquals(money("48.00"), r.summary().change());
        assertEquals(19, f.member("R64565FG4").getLoyaltyPoints());     // Legacy: 19
        assertTrue(f.member("R64565FG4").hasPurchased());
        assertEquals(4, f.product("SNA/1").getQuantity());             // Legacy: 4, understock=true
        assertEquals(1, r.understockedProducts().size());
        assertEquals("SNA/1", r.understockedProducts().get(0).getId());
    }

    @Test
    public void secondPurchaseOfNewMemberGetsSubsequentDiscount() {
        Cart first = checkout.newCart();
        checkout.setCustomer(first, "R64565FG4");
        checkout.addItem(first, "SNA/2", 1);
        checkout.checkout(first, 0, money("1"));

        Cart second = checkout.newCart();
        checkout.setCustomer(second, "R64565FG4");
        checkout.addItem(second, "SNA/2", 1);
        assertEquals("MEMBER_SUBSEQ", checkout.quote(second, 0, BigDecimal.ZERO).discount().getCode());
    }

    @Test
    public void publicCustomerGetsNoDiscountWhenNoCampaignIsRunning() {
        Cart cart = checkout.newCart();
        checkout.addItem(cart, "STA/2", 2);
        CheckoutResult r = checkout.checkout(cart, 0, money("10"));
        assertNull(r.summary().discount());                      // Legacy: public -> null
        assertNull(r.memberPointBalance());
        assertEquals("PUBLIC", r.transaction().customerId());
        assertEquals(money("3.70"), r.summary().change());
    }

    @Test
    public void insufficientPaymentChangesNothing() {
        Cart cart = checkout.newCart();
        checkout.addItem(cart, "STA/2", 1);
        try {
            checkout.checkout(cart, 0, money("1.00"));
            fail();
        } catch (ValidationException e) {
            assertEquals("Insufficient Amount", e.getMessage()); // Legacy: same message
        }
        assertEquals(1000, f.product("STA/2").getQuantity());
        assertEquals(3, f.repos.transactions().findAll().size());
    }

    @Test(expected = ValidationException.class)
    public void emptyCartCannotBeCheckedOut() {
        checkout.checkout(checkout.newCart(), 0, money("10"));
    }

    @Test
    public void receiptContainsTotalsAndMemberInfo() {
        Cart cart = checkout.newCart();
        checkout.setCustomer(cart, "F42563743156");
        checkout.addItem(cart, "CLO/1", 1);
        String receipt = f.services.receipts().format(checkout.checkout(cart, 0, money("20")));
        assertTrue(receipt.contains("Transaction ID: 4"));
        assertTrue(receipt.contains("$21.45"));
        assertTrue(receipt.contains("Point Balance:"));
        assertFalse(receipt.contains("null"));
    }
}
