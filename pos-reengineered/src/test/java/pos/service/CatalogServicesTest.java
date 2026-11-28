package pos.service;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static pos.service.DiscountServiceTest.assertThrows;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import org.junit.Test;

import pos.domain.Product;
import pos.service.ProductService.ProductDraft;
import pos.service.event.Topic;

/** Category, product, member, inventory, report and login services. */
public class CatalogServicesTest {
    private final TestFixture f = new TestFixture();
    private final Services s = f.services;

    @Test
    public void categoryRulesMatchLegacy() {
        assertThrows(() -> s.categories().addCategory(" ", "Blank"));
        assertThrows(() -> s.categories().addCategory("clo", "Duplicate"));   // case-insensitive
        assertThrows(() -> s.categories().addCategory("BOOK", "Too long"));
        assertEquals("BOO", s.categories().addCategory("boo", "Books").getId());
        assertEquals(6, s.categories().listCategories().size());
    }

    @Test
    public void productIdIsCategoryPlusNextSequence() {
        Product p = s.products().addProduct(new ProductDraft("CLO", "Cap", "NUS cap", 50,
                new BigDecimal("8.90"), 7777, 10, 40));
        assertEquals("CLO/3", p.getId());
        Product first = s.products().addProduct(new ProductDraft("DIA", "Planner", "", 5,
                new BigDecimal("4"), 7778, 10, 40));
        assertEquals("DIA/1", first.getId());
    }

    @Test
    public void productRulesMatchLegacy() {
        assertThrows(() -> s.products().addProduct(new ProductDraft("ZZZ", "x", "", 1, BigDecimal.ONE, 1, 1, 1)));
        assertThrows(() -> s.products().addProduct(new ProductDraft("CLO", "x", "", 1, BigDecimal.ONE, 1234, 1, 1)));
        assertThrows(() -> s.products().addProduct(new ProductDraft("CLO", "x", "", -1, BigDecimal.ONE, 1, 1, 1)));
    }

    @Test
    public void memberRegistration() {
        assertThrows(() -> s.members().register("", "No id"));
        assertThrows(() -> s.members().register("ISSAS", "Duplicate"));
        s.members().register("A123", "New Person");
        assertEquals(0, f.member("A123").getLoyaltyPoints());
        assertFalse(f.member("A123").hasPurchased());
    }

    @Test
    public void purchaseOrderRestocksOnlyUnderstockedProducts() {
        f.product("SNA/2").deductStock(70);              // 7 left, threshold 10 -> understock
        List<Product> under = s.inventory().understockedProducts();
        assertEquals(1, under.size());

        List<Product> restocked = s.inventory().generatePurchaseOrder(List.of("SNA/2", "CLO/1"));
        assertEquals(1, restocked.size());                // CLO/1 is not understocked
        assertEquals(107, f.product("SNA/2").getQuantity());
        assertEquals(315, f.product("CLO/1").getQuantity());
        assertTrue(s.inventory().understockedProducts().isEmpty());
        assertThrows(() -> s.inventory().generatePurchaseOrder(List.of()));
    }

    @Test
    public void viewsAreNotifiedWhenDataChanges() {
        int[] calls = {0};
        s.events().subscribe(Topic.MEMBER, t -> calls[0]++);
        s.members().register("B1", "Bob");
        assertEquals(1, calls[0]);
    }

    @Test
    public void transactionReportFiltersInclusiveDateRange() {
        assertEquals(3, s.reports().transactionReport(null, null).size());
        assertEquals(2, s.reports().transactionReport(LocalDate.of(2013, 9, 29), LocalDate.of(2013, 9, 30)).size());
        assertEquals(1, s.reports().transactionReport(LocalDate.of(2013, 9, 30), null).size());
        assertThrows(() -> s.reports().transactionReport(LocalDate.of(2013, 10, 1), LocalDate.of(2013, 9, 1)));
    }

    @Test
    public void loginChecksHashedPassword() {
        assertTrue(s.auth().login("Stacy", "Dean56s"));
        assertFalse(s.auth().login("Stacy", "wrong"));
        assertFalse(s.auth().login("Nobody", "Dean56s"));
    }

    @Test
    public void loyaltyPolicyMatchesLegacyConstants() {
        LoyaltyPolicy p = LoyaltyPolicy.from(TestFixture.config());
        assertEquals(7, p.pointsEarned(new BigDecimal("73.65")));      // floor(73.65 / 10)
        assertEquals(new BigDecimal("15.00"), p.valueOf(3));           // 3 x $5
        assertEquals(13, p.maxRedeemable(150, new BigDecimal("66.28")));
        assertEquals(0, p.maxRedeemable(0, new BigDecimal("66.28")));
    }
}
