package barbershop.model;

import java.math.BigDecimal;

// Helpers for amounts stored in pence
public final class Money {
    private Money() { }

    // "12.50" becomes 1250. Throws NumberFormatException or ArithmeticException if it isn't an amount in pounds
    public static int parse(String pounds) {
        return new BigDecimal(pounds.strip()).movePointRight(2).intValueExact();
    }

    // 1250 becomes "£12.50"
    public static String format(long pence) {
        return String.format("£%d.%02d", pence / 100, Math.abs(pence % 100));
    }
}
