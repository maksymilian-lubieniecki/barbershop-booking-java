package barbershop.service;

import barbershop.model.Appointment;
import barbershop.model.AppointmentStatus;
import barbershop.model.Permission;
import barbershop.model.Treatment;
import barbershop.model.User;
import barbershop.repository.AppointmentRepository;
import barbershop.repository.EmployeeRepository;
import barbershop.repository.TreatmentRepository;
import barbershop.repository.UserRepository;

import java.time.YearMonth;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.stream.Collectors;

// Business reports. Only completed appointments count as money made
public class ReportService {

    // One line of the monthly report
    public record MonthRow(YearMonth month, int appointments, int newClients, int newEmployees, long revenuePence) { }

    private final AppointmentRepository appointments;
    private final UserRepository users;
    private final TreatmentRepository treatments;
    private final EmployeeRepository employees;

    public ReportService(AppointmentRepository appointments, UserRepository users,
                         TreatmentRepository treatments, EmployeeRepository employees) {
        this.appointments = appointments;
        this.users = users;
        this.treatments = treatments;
        this.employees = employees;
    }

    // Every month with an appointment, oldest first
    public List<MonthRow> monthly(User staff) {
        requireReports(staff);
        Map<YearMonth, List<Appointment>> byMonth = appointments.findAll().stream()
                .collect(Collectors.groupingBy(a -> YearMonth.from(a.start()), TreeMap::new, Collectors.toList()));

        List<MonthRow> rows = new ArrayList<>();
        Set<Integer> seenClients = new HashSet<>();
        byMonth.forEach((month, list) -> {
            int newClients = 0;
            long revenue = 0;
            for (Appointment a : list) {
                // A client is new in the month of their first appointment
                if (seenClients.add(a.clientId())) {
                    newClients++;
                }
                if (a.status() == AppointmentStatus.COMPLETED) {
                    revenue += a.pricePence();
                }
            }
            int newEmployees = (int) employees.findAll().stream()
                    .filter(e -> YearMonth.from(e.dateMade()).equals(month)).count();
            rows.add(new MonthRow(month, list.size(), newClients, newEmployees, revenue));
        });
        return rows;
    }

    // How many times each treatment has been booked, most popular first
    public Map<String, Long> treatmentCounts(User staff) {
        requireReports(staff);
        Map<Integer, Long> counts = appointments.findAll().stream()
                .filter(Appointment::isActive)
                .collect(Collectors.groupingBy(Appointment::treatmentId, Collectors.counting()));
        return mostFirst(counts, id -> treatments.findById(id).map(Treatment::name).orElse("Unknown treatment #" + id));
    }

    // Completed appointments per barber, busiest first
    public Map<String, Long> completedByBarber(User staff) {
        requireReports(staff);
        Map<Integer, Long> counts = appointments.findAll().stream()
                .filter(a -> a.status() == AppointmentStatus.COMPLETED)
                .collect(Collectors.groupingBy(Appointment::barberId, Collectors.counting()));

        return mostFirst(counts, id -> users.findById(id).map(User::fullName).orElse("Unknown barber #" + id));
    }

    private static Map<String, Long> mostFirst(Map<Integer, Long> counts, Function<Integer, String> name) {
        Map<String, Long> byName = new LinkedHashMap<>();
        counts.entrySet().stream()
                .sorted(Map.Entry.<Integer, Long>comparingByValue().reversed())
                .forEach(e -> byName.put(name.apply(e.getKey()), e.getValue()));
        return byName;
    }

    // Share of appointments that were cancelled, from 0.0 to 1.0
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
