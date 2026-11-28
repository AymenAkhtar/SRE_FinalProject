package pos.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Money helpers. Legacy used double for prices and totals
 * (e.g. 0.1 + 0.2 != 0.3), which is a classic data smell for currency.
 */
public final class Money {
    public static final BigDecimal ZERO = of(BigDecimal.ZERO);

    private Money() {}

    public static BigDecimal of(BigDecimal value) {
        return (value == null ? BigDecimal.ZERO : value).setScale(2, RoundingMode.HALF_UP);
    }

    public static BigDecimal of(String value) {
        return of(new BigDecimal(value.trim()));
    }

    public static String format(BigDecimal amount) {
        return "$" + of(amount).toPlainString();
    }
}
