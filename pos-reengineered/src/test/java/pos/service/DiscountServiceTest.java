package pos.service;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.junit.Test;

import pos.domain.Discount;
import pos.domain.Member;
import pos.domain.PublicCustomer;
import pos.service.rules.FirstPurchaseRule;
import pos.service.rules.MemberOnlyRule;
import pos.service.rules.SubsequentPurchaseRule;

/** Discount availability and eligibility rules (legacy: Discount + DiscountManager.getMaxDiscount). */
public class DiscountServiceTest {
    private final Discount presidentBirthday = new Discount("PRESIDENT_BDAY", "", LocalDate.of(2014, 2, 1), 7,
            new BigDecimal("20"), Discount.Audience.ALL_CUSTOMERS);

    @Test
    public void periodIsInclusiveOfStartAndLastDay() {
        assertFalse(presidentBirthday.isAvailableOn(LocalDate.of(2014, 1, 31)));
        assertTrue(presidentBirthday.isAvailableOn(LocalDate.of(2014, 2, 1)));
        assertTrue(presidentBirthday.isAvailableOn(LocalDate.of(2014, 2, 8)));  // start + 7 days
        assertFalse(presidentBirthday.isAvailableOn(LocalDate.of(2014, 2, 9)));
    }

    @Test
    public void alwaysDiscountIsAlwaysAvailable() {
        Discount always = new Discount("X", "", null, null, BigDecimal.TEN, Discount.Audience.ALL_CUSTOMERS);
        assertTrue(always.isAvailableOn(LocalDate.of(1990, 1, 1)));
        assertTrue(always.isAvailableOn(LocalDate.of(2099, 1, 1)));
    }

    @Test
    public void eachEligibilityRuleWorksOnItsOwn() {
        Discount memberOnly = new Discount("MEMBER_FIRST", "", null, null, BigDecimal.TEN,
                Discount.Audience.MEMBERS_ONLY);
        Member newMember = Member.newMember("N1", "New");
        Member oldMember = new Member("O1", "Old", 5, true);

        assertFalse(new MemberOnlyRule().permits(memberOnly, PublicCustomer.getInstance()));
        assertTrue(new MemberOnlyRule().permits(memberOnly, newMember));
        assertTrue(new FirstPurchaseRule("MEMBER_FIRST").permits(memberOnly, newMember));
        assertFalse(new FirstPurchaseRule("MEMBER_FIRST").permits(memberOnly, oldMember));
        // rule ignores discounts with other codes
        assertTrue(new SubsequentPurchaseRule("MEMBER_SUBSEQ").permits(memberOnly, newMember));
    }

    @Test
    public void orientationDayBeatsMemberDiscountForMembers() {
        // On 2014-02-03 CENTENARY 15%, PRESIDENT_BDAY 20% and ORIENTATION_DAY 50% are all running.
        TestFixture f = new TestFixture(LocalDate.of(2014, 2, 3));
        assertEquals("ORIENTATION_DAY", f.services.discounts()
                .bestDiscountFor(f.member("F42563743156")).orElseThrow().getCode());
        assertEquals("ORIENTATION_DAY", f.services.discounts()
                .bestDiscountFor(PublicCustomer.getInstance()).orElseThrow().getCode());
    }

    @Test
    public void publicCustomerNeverGetsMemberDiscount() {
        TestFixture f = new TestFixture();  // 2026: no public campaign running
        assertTrue(f.services.discounts().bestDiscountFor(PublicCustomer.getInstance()).isEmpty());
    }

    @Test
    public void addDiscountValidatesInput() {
        DiscountService s = new TestFixture().services.discounts();
        assertThrows(() -> s.addDiscount("", "d", null, null, BigDecimal.TEN, Discount.Audience.ALL_CUSTOMERS));
        assertThrows(() -> s.addDiscount("member_first", "dup", null, null, BigDecimal.TEN,
                Discount.Audience.ALL_CUSTOMERS));
        assertThrows(() -> s.addDiscount("BIG", "d", null, null, new BigDecimal("101"),
                Discount.Audience.ALL_CUSTOMERS));
        assertThrows(() -> s.addDiscount("NEG", "d", null, -1, BigDecimal.TEN, Discount.Audience.ALL_CUSTOMERS));

        s.addDiscount("xmas", "Christmas", LocalDate.of(2026, 12, 25), 1, new BigDecimal("5"),
                Discount.Audience.ALL_CUSTOMERS);
        assertEquals(6, s.listDiscounts().size());
    }

    static void assertThrows(Runnable r) {
        try {
            r.run();
        } catch (ValidationException expected) {
            return;
        }
        throw new AssertionError("Expected ValidationException");
    }
}
