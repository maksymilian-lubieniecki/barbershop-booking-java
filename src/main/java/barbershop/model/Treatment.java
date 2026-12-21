package barbershop.model;

// Prices are in pence because doubles are not exact for money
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
