package pos.domain;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;

/**
 * A discount campaign.
 *
 * Legacy data smells removed: "ALWAYS" strings and -1 meant "no limit";
 * now a null start date / null period means "always applicable", and the
 * M/A flag is the {@link Audience} enum.
 */
public final class Discount {
    public enum Audience { MEMBERS_ONLY, ALL_CUSTOMERS }

    private final String code;
    private final String description;
    private final LocalDate startDate;   // null = always
    private final Integer periodDays;    // null = no end
    private final BigDecimal percent;
    private final Audience audience;

    public Discount(String code, String description, LocalDate startDate, Integer periodDays,
                    BigDecimal percent, Audience audience) {
        this.code = Objects.requireNonNull(code).trim().toUpperCase();
        this.description = description == null ? "" : description.trim();
        this.startDate = startDate;
        this.periodDays = periodDays;
        this.percent = Objects.requireNonNull(percent);
        this.audience = Objects.requireNonNull(audience);
    }

    public String getCode() { return code; }
    public String getDescription() { return description; }
    public LocalDate getStartDate() { return startDate; }
    public Integer getPeriodDays() { return periodDays; }
    public BigDecimal getPercent() { return percent; }
    public Audience getAudience() { return audience; }
    public boolean isMemberOnly() { return audience == Audience.MEMBERS_ONLY; }

    /**
     * Same rule as legacy Discount.isDiscountAvailable(), but the date is a
     * parameter instead of "new Date()" inside the method, so it is testable.
     * Valid from startDate up to and including startDate + periodDays.
     */
    public boolean isAvailableOn(LocalDate day) {
        if (startDate == null) return true;
        if (startDate.isAfter(day)) return false;
        if (periodDays == null) return true;
        return !startDate.plusDays(periodDays).isBefore(day);
    }

    /** Discount amount for a subtotal, rounded to cents. */
    public BigDecimal amountOf(BigDecimal subtotal) {
        return Money.of(subtotal.multiply(percent).divide(BigDecimal.valueOf(100)));
    }
}
