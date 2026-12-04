package io.github.maksymilianlubieniecki.barbershop.model;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class ModelTest {

    @Test
    void clientNeedsAName() {
        assertThrows(IllegalArgumentException.class, () -> new Client(0, " ", "07700900001", ""));
    }

    @Test
    void clientNeedsAPhoneOrEmail() {
        assertThrows(IllegalArgumentException.class, () -> new Client(0, "Tom", "", ""));
        assertDoesNotThrow(() -> new Client(0, "Tom", "", "tom@example.com"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"12345", "07700 9000", "phone"})
    void rejectsBadPhoneNumbers(String phone) {
        assertThrows(IllegalArgumentException.class, () -> new Client(0, "Tom", phone, ""));
    }

    @Test
    void phoneSpacesAreRemoved() {
        assertEquals("07700900001", new Client(0, "Tom", "07700 900 001", "").phone());
    }

    @Test
    void treatmentDurationMustBeA15MinuteMultiple() {
        assertThrows(IllegalArgumentException.class, () -> new Treatment(0, "Odd", 20, 1000));
    }

    @Test
    void overlapIgnoresTouchingEnds() {
        var a = new Appointment(1, 1, 1, 1, LocalDateTime.of(2026, 12, 7, 10, 0), 30, 1500, AppointmentStatus.BOOKED);
        assertTrue(a.overlaps(LocalDateTime.of(2026, 12, 7, 10, 15), LocalDateTime.of(2026, 12, 7, 10, 45)));
        assertFalse(a.overlaps(LocalDateTime.of(2026, 12, 7, 10, 30), LocalDateTime.of(2026, 12, 7, 11, 0)));
        assertFalse(a.overlaps(LocalDateTime.of(2026, 12, 7, 9, 30), LocalDateTime.of(2026, 12, 7, 10, 0)));
    }

    @Test
    void rolesHaveTheRightPermissions() {
        assertTrue(Role.OWNER.can(Permission.VIEW_REPORTS));
        assertFalse(Role.RECEPTIONIST.can(Permission.VIEW_REPORTS));
        assertFalse(Role.BARBER.can(Permission.BOOK_APPOINTMENTS));
        assertTrue(Role.BARBER.can(Permission.VIEW_OWN_SCHEDULE));
    }

    @Test
    void formatsMoney() {
        assertEquals("£12.50", Money.format(1250));
        assertEquals("£0.05", Money.format(5));
    }
}
