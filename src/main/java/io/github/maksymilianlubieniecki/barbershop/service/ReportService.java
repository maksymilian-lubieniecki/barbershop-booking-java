package io.github.maksymilianlubieniecki.barbershop.service;

import io.github.maksymilianlubieniecki.barbershop.model.Appointment;
import io.github.maksymilianlubieniecki.barbershop.model.AppointmentStatus;
import io.github.maksymilianlubieniecki.barbershop.model.Permission;
import io.github.maksymilianlubieniecki.barbershop.model.User;
import io.github.maksymilianlubieniecki.barbershop.repository.AppointmentRepository;
import io.github.maksymilianlubieniecki.barbershop.repository.UserRepository;

import java.time.YearMonth;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

/** Business reports for the owner. Only completed appointments count as money made. */
public class ReportService {

    private final AppointmentRepository appointments;
    private final UserRepository users;

    public ReportService(AppointmentRepository appointments, UserRepository users) {
        this.appointments = appointments;
        this.users = users;
    }

    /** Pence taken per month, oldest month first. */
    public Map<YearMonth, Long> revenueByMonth(User staff) {
        requireReports(staff);
        return appointments.findAll().stream()
                .filter(a -> a.status() == AppointmentStatus.COMPLETED)
                .collect(Collectors.groupingBy(a -> YearMonth.from(a.start()), TreeMap::new,
                        Collectors.summingLong(Appointment::pricePence)));
    }

    /** Completed appointments per barber, busiest first. */
    public Map<String, Long> completedByBarber(User staff) {
        requireReports(staff);
        Map<Integer, Long> counts = appointments.findAll().stream()
                .filter(a -> a.status() == AppointmentStatus.COMPLETED)
                .collect(Collectors.groupingBy(Appointment::barberId, Collectors.counting()));

        Map<String, Long> byName = new LinkedHashMap<>();
        counts.entrySet().stream()
                .sorted(Map.Entry.<Integer, Long>comparingByValue().reversed())
                .forEach(e -> byName.put(
                        users.findById(e.getKey()).map(User::fullName).orElse("Unknown barber #" + e.getKey()),
                        e.getValue()));
        return byName;
    }

    /** Share of appointments that were cancelled, from 0.0 to 1.0. */
    public double cancellationRate(User staff) {
        requireReports(staff);
        var all = appointments.findAll();
        if (all.isEmpty()) {
            return 0.0;
        }
        long cancelled = all.stream().filter(a -> a.status() == AppointmentStatus.CANCELLED).count();
        return (double) cancelled / all.size();
    }

    private static void requireReports(User staff) {
        if (staff == null || !staff.can(Permission.VIEW_REPORTS)) {
            throw new BookingException("You don't have permission to view reports");
        }
    }
}
