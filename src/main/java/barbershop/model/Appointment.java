package barbershop.model;

import java.time.LocalDateTime;
import java.util.Objects;

// Price and length are copied from the treatment, so old bookings keep their old price
public record Appointment(int id, int clientId, int barberId, int treatmentId,
                          LocalDateTime start, int durationMinutes, int pricePence,
                          AppointmentStatus status) {

    public Appointment {
        Objects.requireNonNull(start, "start");
        Objects.requireNonNull(status, "status");
        if (durationMinutes <= 0) throw new IllegalArgumentException("Duration must be positive");
    }

    public LocalDateTime end() {
        return start.plusMinutes(durationMinutes);
    }

    // True if the two time ranges share any minute. Back-to-back appointments do not overlap
    public boolean overlaps(LocalDateTime otherStart, LocalDateTime otherEnd) {
        return start.isBefore(otherEnd) && otherStart.isBefore(end());
    }

    public boolean isActive() {
        return status != AppointmentStatus.CANCELLED;
    }

    public Appointment withId(int newId) {
        return new Appointment(newId, clientId, barberId, treatmentId, start, durationMinutes, pricePence, status);
    }

    public Appointment withStatus(AppointmentStatus newStatus) {
        return new Appointment(id, clientId, barberId, treatmentId, start, durationMinutes, pricePence, newStatus);
    }
}
