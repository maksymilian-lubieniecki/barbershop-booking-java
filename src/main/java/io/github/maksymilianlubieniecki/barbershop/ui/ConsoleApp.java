package io.github.maksymilianlubieniecki.barbershop.ui;

import io.github.maksymilianlubieniecki.barbershop.model.Appointment;
import io.github.maksymilianlubieniecki.barbershop.model.Client;
import io.github.maksymilianlubieniecki.barbershop.model.Money;
import io.github.maksymilianlubieniecki.barbershop.model.Permission;
import io.github.maksymilianlubieniecki.barbershop.model.Role;
import io.github.maksymilianlubieniecki.barbershop.model.Treatment;
import io.github.maksymilianlubieniecki.barbershop.model.User;
import io.github.maksymilianlubieniecki.barbershop.repository.ClientRepository;
import io.github.maksymilianlubieniecki.barbershop.repository.TreatmentRepository;
import io.github.maksymilianlubieniecki.barbershop.repository.UserRepository;
import io.github.maksymilianlubieniecki.barbershop.repository.sqlite.DataAccessException;
import io.github.maksymilianlubieniecki.barbershop.service.AuthException;
import io.github.maksymilianlubieniecki.barbershop.service.AuthService;
import io.github.maksymilianlubieniecki.barbershop.service.BookingException;
import io.github.maksymilianlubieniecki.barbershop.service.BookingService;
import io.github.maksymilianlubieniecki.barbershop.service.ClientService;
import io.github.maksymilianlubieniecki.barbershop.service.ReportService;

import java.io.PrintStream;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Text-menu front end. It only talks to the services, so a graphical front end
 * (Swing or JavaFX) could replace this class without touching the booking rules.
 * Each user only sees the menu options their role allows.
 */
public class ConsoleApp {

    /** One line in a menu, shown only if the user has the permission. */
    private record MenuItem(String label, Permission needs, Runnable action) { }

    private final AuthService auth;
    private final BookingService bookings;
    private final ClientService clientService;
    private final ReportService reports;
    private final UserRepository users;
    private final ClientRepository clients;
    private final TreatmentRepository treatments;
    private final Input input;
    private final PrintStream out;
    private final Clock clock;

    private User current;

    public ConsoleApp(AuthService auth, BookingService bookings, ClientService clientService, ReportService reports,
                      UserRepository users, ClientRepository clients, TreatmentRepository treatments,
                      Input input, PrintStream out, Clock clock) {
        this.auth = auth;
        this.bookings = bookings;
        this.clientService = clientService;
        this.reports = reports;
        this.users = users;
        this.clients = clients;
        this.treatments = treatments;
        this.input = input;
        this.out = out;
        this.clock = clock;
    }

    public void run() {
        out.println("=== Barber Club booking system ===");
        try {
            while (true) {
                current = null;
                signIn();
                mainMenu();
            }
        } catch (Input.EndOfInput e) {
            out.println();
            out.println("Goodbye!");
        }
    }

    private void signIn() {
        while (current == null) {
            out.println();
            String username = input.required("Username");
            String password = input.required("Password");
            try {
                current = auth.login(username, password);
                out.println("Welcome, " + current + ".");
            } catch (AuthException e) {
                out.println("  " + e.getMessage());
            }
        }
    }

    private void mainMenu() {
        List<MenuItem> all = List.of(
                new MenuItem("Today's appointments", Permission.VIEW_ALL_APPOINTMENTS, this::showDay),
                new MenuItem("My schedule", Permission.VIEW_OWN_SCHEDULE, this::showMySchedule),
                new MenuItem("Book an appointment", Permission.BOOK_APPOINTMENTS, this::book),
                new MenuItem("Cancel an appointment", Permission.BOOK_APPOINTMENTS, this::cancel),
                new MenuItem("Mark an appointment as done", Permission.COMPLETE_APPOINTMENTS, this::complete),
                new MenuItem("Find or add clients", Permission.MANAGE_CLIENTS, this::clientsMenu),
                new MenuItem("Add a member of staff", Permission.MANAGE_STAFF, this::addStaff),
                new MenuItem("Reports", Permission.VIEW_REPORTS, this::showReports));
        List<MenuItem> mine = all.stream().filter(item -> current.can(item.needs())).toList();

        while (true) {
            out.println();
            out.println("--- Main menu (" + current.role().displayName() + ") ---");
            for (int i = 0; i < mine.size(); i++) {
                out.printf("%d. %s%n", i + 1, mine.get(i).label());
            }
            out.println("0. Sign out");
            int choice = input.number("Choose", 0, mine.size());
            if (choice == 0) {
                return;
            }
            try {
                mine.get(choice - 1).action().run();
            } catch (BookingException | AuthException | IllegalArgumentException | DataAccessException e) {
                out.println("  " + e.getMessage());
            }
        }
    }

    // ---- Appointments -------------------------------------------------------

    private void showDay() {
        LocalDate date = input.date("Which day", today());
        printAppointments(bookings.day(current, date));
    }

    private void showMySchedule() {
        LocalDate date = input.date("Which day", today());
        printAppointments(bookings.schedule(current, current.id(), date));
    }

    private void book() {
        Client client = pickClient();
        if (client == null) {
            return;
        }
        User barber = pick("Barber", users.findBarbers());
        Treatment treatment = pick("Treatment", treatments.findAll());
        LocalDate date = input.date("Date", today());

        List<LocalTime> free = bookings.availableSlots(barber.id(), treatment.id(), date);
        if (free.isEmpty()) {
            out.println("  " + barber.fullName() + " has no free slots that day.");
            return;
        }
        out.println("Free start times: " + String.join(", ", free.stream().map(LocalTime::toString).toList()));
        LocalTime time = input.time("Start time");
        Appointment a = bookings.book(current, client.id(), barber.id(), treatment.id(), date.atTime(time));
        out.printf("Booked #%d: %s with %s, %s at %s (%s).%n", a.id(), treatment.name(), barber.fullName(),
                date, time, Money.format(a.pricePence()));
    }

    private void cancel() {
        int id = input.number("Appointment number", 1, Integer.MAX_VALUE);
        bookings.cancel(current, id);
        out.println("Appointment #" + id + " cancelled.");
    }

    private void complete() {
        int id = input.number("Appointment number", 1, Integer.MAX_VALUE);
        bookings.complete(current, id);
        out.println("Appointment #" + id + " marked as done.");
    }

    private void printAppointments(List<Appointment> list) {
        if (list.isEmpty()) {
            out.println("  No appointments.");
            return;
        }
        out.printf("  %-5s %-6s %-18s %-16s %-14s %-8s %s%n", "#", "Time", "Client", "Barber", "Treatment", "Price", "Status");
        for (Appointment a : list) {
            out.printf("  %-5d %-6s %-18s %-16s %-14s %-8s %s%n",
                    a.id(),
                    a.start().toLocalTime(),
                    clients.findById(a.clientId()).map(Client::name).orElse("?"),
                    users.findById(a.barberId()).map(User::fullName).orElse("?"),
                    treatments.findById(a.treatmentId()).map(Treatment::name).orElse("?"),
                    Money.format(a.pricePence()),
                    a.status());
        }
    }

    // ---- Clients ------------------------------------------------------------

    private void clientsMenu() {
        String text = input.text("Search by name, phone or email (blank for everyone)");
        List<Client> found = clientService.search(current, text);
        found.forEach(c -> out.printf("  %-4d %-20s %-14s %s%n", c.id(), c.name(), c.phone(), c.email()));
        if (found.isEmpty()) {
            out.println("  No clients found.");
        }
        if (input.yes("Add a new client")) {
            addClient();
        }
    }

    private Client addClient() {
        String name = input.required("Name");
        String phone = input.text("Phone (optional)");
        String email = input.text("Email (optional)");
        Client c = clientService.add(current, name, phone, email);
        out.println("  Added " + c.name() + " as client #" + c.id() + ".");
        return c;
    }

    private Client pickClient() {
        String text = input.text("Client name, phone or email (blank to add a new client)");
        if (text.isEmpty()) {
            return addClient();
        }
        List<Client> found = clientService.search(current, text);
        if (found.isEmpty()) {
            out.println("  No match.");
            return input.yes("Add them as a new client") ? addClient() : null;
        }
        return pick("Client", found);
    }

    // ---- Staff and reports ---------------------------------------------------

    private void addStaff() {
        String fullName = input.required("Full name");
        String username = input.required("Username");
        String password = input.required("Temporary password (8+ characters)");
        Role role = pick("Role", List.of(Role.values()));
        User u = auth.register(current, username, password, role, fullName);
        out.println("  Added " + u + ".");
    }

    private void showReports() {
        out.println("Money taken per month:");
        Map<YearMonth, Long> revenue = reports.revenueByMonth(current);
        long max = revenue.values().stream().mapToLong(Long::longValue).max().orElse(1);
        revenue.forEach((month, pence) -> out.printf("  %s  %-10s %s%n",
                month, Money.format(pence), "#".repeat((int) (30 * pence / max))));

        out.println("Completed appointments per barber:");
        reports.completedByBarber(current).forEach((name, count) -> out.printf("  %-16s %d%n", name, count));

        out.printf("Cancellation rate: %.1f%%%n", reports.cancellationRate(current) * 100);
    }

    // ---- Helpers --------------------------------------------------------------

    /** Lists the options with numbers and returns the one chosen. */
    private <T> T pick(String what, List<T> options) {
        if (options.isEmpty()) {
            throw new BookingException("There are no " + what.toLowerCase() + "s to choose from");
        }
        List<T> list = new ArrayList<>(options);
        for (int i = 0; i < list.size(); i++) {
            out.printf("  %d. %s%n", i + 1, describe(list.get(i)));
        }
        return list.get(input.number(what, 1, list.size()) - 1);
    }

    private static String describe(Object o) {
        if (o instanceof Treatment t) {
            return t.name() + " (" + t.durationMinutes() + " min, " + t.formattedPrice() + ")";
        }
        if (o instanceof Client c) {
            return c.name() + (c.phone().isEmpty() ? "" : ", " + c.phone());
        }
        if (o instanceof User u) {
            return u.fullName();
        }
        if (o instanceof Role r) {
            return r.displayName();
        }
        return o.toString();
    }

    private LocalDate today() {
        return LocalDate.now(clock);
    }
}
