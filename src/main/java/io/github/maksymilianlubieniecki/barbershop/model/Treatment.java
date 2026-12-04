package io.github.maksymilianlubieniecki.barbershop.model;

/**
 * Something a customer can book, such as a skin fade or a beard trim.
 * Prices are kept in pence as whole numbers, because doubles can't store
 * money exactly (0.1 + 0.2 != 0.3).
 */
public record Treatment(int id, String name, int durationMinutes, int pricePence) {

    public Treatment {
        if (name == null || name.isBlank()) throw new IllegalArgumentException("Treatment name is required");
        if (durationMinutes <= 0 || durationMinutes % 15 != 0) {
            throw new IllegalArgumentException("Duration must be a positive multiple of 15 minutes");
        }
        if (pricePence < 0) throw new IllegalArgumentException("Price cannot be negative");
    }

    public String formattedPrice() {
        return Money.format(pricePence);
    }
}
