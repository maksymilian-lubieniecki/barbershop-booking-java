package io.github.maksymilianlubieniecki.barbershop.service;

import io.github.maksymilianlubieniecki.barbershop.model.Appointment;
import io.github.maksymilianlubieniecki.barbershop.model.AppointmentStatus;
import io.github.maksymilianlubieniecki.barbershop.model.Role;
import io.github.maksymilianlubieniecki.barbershop.model.User;
import io.github.maksymilianlubieniecki.barbershop.support.InMemoryRepositories;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class ReportServiceTest {

    private ReportService reports;
    private User owner;
    private User receptionist;

    @BeforeEach
    void setUp() {
        var users = new InMemoryRepositories.Users();
        var appointments = new InMemoryRepositories.Appointments();
        owner = users.save(new User(0, "owner", "x", Role.OWNER, "Olivia"));
        receptionist = users.save(new User(0, "rachel", "x", Role.RECEPTIONIST, "Rachel"));
        User jack = users.save(new User(0, "jack", "x", Role.BARBER, "Jack"));
        User sam = users.save(new User(0, "sam", "x", Role.BARBER, "Sam"));

        appointments.save(appt(jack, LocalDateTime.of(2026, 10, 5, 10, 0), 1500, AppointmentStatus.COMPLETED));
        appointments.save(appt(jack, LocalDateTime.of(2026, 10, 6, 10, 0), 2000, AppointmentStatus.COMPLETED));
        appointments.save(appt(sam, LocalDateTime.of(2026, 11, 2, 10, 0), 2500, AppointmentStatus.COMPLETED));
        appointments.save(appt(sam, LocalDateTime.of(2026, 11, 3, 10, 0), 9999, AppointmentStatus.CANCELLED));

        reports = new ReportService(appointments, users);
    }

    private static Appointment appt(User barber, LocalDateTime start, int price, AppointmentStatus status) {
        return new Appointment(0, 1, barber.id(), 1, start, 30, price, status);
    }

    @Test
    void revenueCountsOnlyCompletedAppointments() {
        Map<YearMonth, Long> revenue = reports.revenueByMonth(owner);
        assertEquals(List.of(YearMonth.of(2026, 10), YearMonth.of(2026, 11)), List.copyOf(revenue.keySet()));
        assertEquals(3500L, revenue.get(YearMonth.of(2026, 10)));
        assertEquals(2500L, revenue.get(YearMonth.of(2026, 11)));
    }

    @Test
    void busiestBarberComesFirst() {
        assertEquals(List.of("Jack", "Sam"), List.copyOf(reports.completedByBarber(owner).keySet()));
    }

    @Test
    void cancellationRate() {
        assertEquals(0.25, reports.cancellationRate(owner), 1e-9);
    }

    @Test
    void receptionistsCannotSeeReports() {
        assertThrows(BookingException.class, () -> reports.revenueByMonth(receptionist));
    }
}
