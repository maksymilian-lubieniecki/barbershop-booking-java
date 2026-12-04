package io.github.maksymilianlubieniecki.barbershop.model;

/** Helpers for amounts stored in pence. */
public final class Money {
    private Money() { }

    /** 1250 becomes "£12.50". */
    public static String format(long pence) {
        return String.format("£%d.%02d", pence / 100, Math.abs(pence % 100));
    }
}
