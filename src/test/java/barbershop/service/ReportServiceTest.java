package barbershop.service;

import barbershop.model.Appointment;
import barbershop.model.AppointmentStatus;
import barbershop.model.Employee;
import barbershop.model.Role;
import barbershop.model.Treatment;
import barbershop.model.User;
import barbershop.support.InMemoryRepositories;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class ReportServiceTest {

    private ReportService reports;
    private User owner;
    private User jack;

    @BeforeEach
    void setUp() {
        var users = new InMemoryRepositories.Users();
        var appointments = new InMemoryRepositories.Appointments();
        owner = users.save(new User(0, "owner", "x", Role.OWNER, "Olivia"));
        jack = users.save(new User(0, "jack", "x", Role.BARBER, "Jack"));
        User sam = users.save(new User(0, "sam", "x", Role.BARBER, "Sam"));

        appointments.save(appt(jack, LocalDateTime.of(2026, 10, 5, 10, 0), 1500, AppointmentStatus.COMPLETED));
        appointments.save(appt(jack, LocalDateTime.of(2026, 10, 6, 10, 0), 2000, AppointmentStatus.COMPLETED));
        appointments.save(appt(sam, LocalDateTime.of(2026, 11, 2, 10, 0), 2500, AppointmentStatus.COMPLETED));
        appointments.save(appt(sam, LocalDateTime.of(2026, 11, 3, 10, 0), 9999, AppointmentStatus.CANCELLED));

        var treatments = new InMemoryRepositories.Treatments();
        treatments.save(new Treatment(0, "Hair Cut", 30, 1500));
        var employees = new InMemoryRepositories.Employees();
        employees.save(new Employee(jack.id(), "", "", LocalDate.of(2026, 10, 1), 0, 0));

        reports = new ReportService(appointments, users, treatments, employees);
    }

    private static Appointment appt(User barber, LocalDateTime start, int price, AppointmentStatus status) {
        return new Appointment(0, 1, barber.id(), 1, start, 30, price, status);
    }

    @Test
    void monthlyReportCountsNewClientsOnceAndOnlyCompletedMoney() {
        var october = new ReportService.MonthRow(YearMonth.of(2026, 10), 2, 1, 1, 3500);
        var november = new ReportService.MonthRow(YearMonth.of(2026, 11), 2, 0, 0, 2500);
        assertEquals(List.of(october, november), reports.monthly(owner));
    }

    @Test
    void treatmentCountsLeaveOutCancelledAppointments() {
        assertEquals(Map.of("Hair Cut", 3L), reports.treatmentCounts(owner));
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
    void barbersCannotSeeReports() {
        assertThrows(BookingException.class, () -> reports.monthly(jack));
    }
}
