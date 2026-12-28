package barbershop.ui;

import barbershop.model.Appointment;
import barbershop.model.Client;
import barbershop.model.Employee;
import barbershop.model.Money;
import barbershop.model.Permission;
import barbershop.model.Role;
import barbershop.model.Treatment;
import barbershop.model.User;
import barbershop.repository.ClientRepository;
import barbershop.repository.TreatmentRepository;
import barbershop.repository.UserRepository;
import barbershop.repository.sqlite.DataAccessException;
import barbershop.service.AuthException;
import barbershop.service.AuthService;
import barbershop.service.BookingException;
import barbershop.service.BookingService;
import barbershop.service.ClientService;
import barbershop.service.EmailVerification;
import barbershop.service.ReportService;
import barbershop.service.StaffService;

import java.io.PrintStream;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

// Text menu. Users only see the options their role allows
public class ConsoleApp {

    // One line in a menu, shown only if the user has the permission
    private record MenuItem(String label, Permission needs, Runnable action) { }

    // What someone picked while booking
    private record Slot(User barber, Treatment treatment, LocalDateTime start) { }

    private final AuthService auth;
    private final BookingService bookings;
    private final ClientService clientService;
    private final StaffService staffService;
    private final ReportService reports;
    private final UserRepository users;
    private final ClientRepository clients;
    private final TreatmentRepository treatments;
    private final Input input;
    private final PrintStream out;
    private final Clock clock;

    private User current;

    public ConsoleApp(AuthService auth, BookingService bookings, ClientService clientService,
                      StaffService staffService, ReportService reports,
                      UserRepository users, ClientRepository clients, TreatmentRepository treatments,
                      Input input, PrintStream out, Clock clock) {
        this.auth = auth;
        this.bookings = bookings;
        this.clientService = clientService;
        this.staffService = staffService;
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
            startScreen();
        } catch (Input.EndOfInput e) {
            out.println();
        }
        out.println("Goodbye!");
    }

    private void startScreen() {
        while (true) {
            out.println();
            out.println("1. Staff login");
            out.println("2. Book an appointment");
            out.println("0. Exit");
            switch (input.number("Choose", 0, 2)) {
                case 1 -> {
                    if (signIn()) {
                        mainMenu();
                    }
                    current = null;
                }
                case 2 -> tryTo(this::customerBooking);
                default -> { return; }
            }
        }
    }

    private boolean signIn() {
        String username = input.required("Username");
        String password = input.required("Password");
        try {
            current = auth.login(username, password);
            out.println("Welcome, " + current + ".");
            return true;
        } catch (AuthException e) {
            out.println("  " + e.getMessage());
            return false;
        }
    }

    // CUSTOMER BOOKING

    private void customerBooking() {
        String name = input.required("Your name");
        String phone = input.required("Phone number");
        String email = input.required("Email");
        Client details = new Client(0, name, phone, email);

        Slot slot = pickSlot();
        if (slot == null || !confirmCode(details.name())) {
            return;
        }
        Appointment a = bookings.bookOnline(details.name(), details.phone(), details.email(),
                slot.barber().id(), slot.treatment().id(), slot.start());
        printBooked(a, slot);
    }

    // There's no email account set up, so the code is shown here like in the Python version's demo mode
    private boolean confirmCode(String name) {
        EmailVerification verification = new EmailVerification();
        out.println("[Demo mode] Verification code for " + name + ": " + verification.generateCode());
        for (int tries = 0; tries < 3; tries++) {
            if (verification.verify(input.required("Enter the 6-digit code"))) {
                return true;
            }
            out.println("  Incorrect code.");
        }
        out.println("  Booking cancelled.");
        return false;
    }

    private void mainMenu() {
        List<MenuItem> all = List.of(
                new MenuItem("Today's appointments", Permission.VIEW_ALL_APPOINTMENTS, this::showDay),
                new MenuItem("My schedule", Permission.VIEW_OWN_SCHEDULE, this::showMySchedule),
                new MenuItem("Book an appointment", Permission.BOOK_APPOINTMENTS, this::book),
                new MenuItem("Cancel an appointment", Permission.BOOK_APPOINTMENTS, this::cancel),
                new MenuItem("Mark an appointment as done", Permission.COMPLETE_APPOINTMENTS, this::complete),
                new MenuItem("Clients", Permission.MANAGE_CLIENTS, this::clientsMenu),
                new MenuItem("Employees", Permission.VIEW_STAFF, this::showStaff),
                new MenuItem("Add an employee", Permission.MANAGE_STAFF, this::addStaff),
                new MenuItem("Reset a password", Permission.MANAGE_STAFF, this::resetPassword),
                new MenuItem("Payslips", Permission.MANAGE_PAYSLIPS, this::payslips),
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
            tryTo(mine.get(choice - 1).action());
        }
    }

    // Shows the message if a rule is broken, then goes back to the menu
    private void tryTo(Runnable action) {
        try {
            action.run();
        } catch (BookingException | AuthException | IllegalArgumentException | DataAccessException e) {
            out.println("  " + e.getMessage());
        }
    }

    // APPOINTMENTS

    private void showDay() {
        LocalDate date = input.date("Which day", today());
        printAppointments(bookings.day(current, date));
    }

    private void showMySchedule() {
        LocalDate date = input.date("Which day", today());
        printAppointments(bookings.mySchedule(current, date));
    }

    private void book() {
        Client client = pickClient();
        if (client == null) {
            return;
        }
        Slot slot = pickSlot();
        if (slot != null) {
            printBooked(bookings.book(current, client.id(), slot.barber().id(), slot.treatment().id(), slot.start()), slot);
        }
    }

    private Slot pickSlot() {
        User barber = pick("Barber", users.findBarbers());
        Treatment treatment = pick("Treatment", treatments.findAll());
        LocalDate date = input.date("Date", today());

        List<LocalTime> free = bookings.availableSlots(barber.id(), treatment.id(), date);
        if (free.isEmpty()) {
            out.println("  " + barber.fullName() + " has no free slots that day.");
            return null;
        }
        out.println("Free start times: " + String.join(", ", free.stream().map(LocalTime::toString).toList()));
        LocalTime time = input.time("Start time");
        return new Slot(barber, treatment, date.atTime(time));
    }

    private void printBooked(Appointment a, Slot slot) {
        out.printf("Booked #%d: %s with %s, %s at %s (%s).%n", a.id(), slot.treatment().name(),
                slot.barber().fullName(), a.start().toLocalDate(), a.start().toLocalTime(), Money.format(a.pricePence()));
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
        out.printf("  %-5s %-6s %-18s %-16s %-22s %-8s %s%n", "#", "Time", "Client", "Barber", "Treatment", "Price", "Status");
        for (Appointment a : list) {
            out.printf("  %-5d %-6s %-18s %-16s %-22s %-8s %s%n",
                    a.id(),
                    a.start().toLocalTime(),
                    clients.findById(a.clientId()).map(Client::name).orElse("?"),
                    users.findById(a.barberId()).map(User::fullName).orElse("?"),
                    treatments.findById(a.treatmentId()).map(Treatment::name).orElse("?"),
                    Money.format(a.pricePence()),
                    a.status());
        }
    }

    // CLIENTS

    private void clientsMenu() {
        String text = input.text("Search by name, phone or email (blank for everyone)");
        List<Client> found = clientService.search(current, text);
        found.forEach(c -> out.printf("  %-4d %-20s %-14s %s%n", c.id(), c.name(), c.phone(), c.email()));
        if (found.isEmpty()) {
            out.println("  No clients found.");
        }
        out.println("1. Add   2. Edit   3. Delete   0. Back");
        switch (input.number("Choose", 0, 3)) {
            case 1 -> addClient();
            case 2 -> editClient();
            case 3 -> deleteClient();
            default -> { }
        }
    }

    private void editClient() {
        Client c = findClient();
        String name = input.edit("Name", c.name());
        String phone = input.edit("Phone", c.phone());
        String email = input.edit("Email", c.email());
        clientService.update(current, new Client(c.id(), name, phone, email));
        out.println("  Client #" + c.id() + " updated.");
    }

    private void deleteClient() {
        Client c = findClient();
        if (input.yes("Delete " + c.name())) {
            clientService.delete(current, c.id());
            out.println("  Client #" + c.id() + " deleted.");
        }
    }

    private Client findClient() {
        int id = input.number("Client number", 1, Integer.MAX_VALUE);
        return clients.findById(id).orElseThrow(() -> new BookingException("No client with id " + id));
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

    // EMPLOYEES AND PAYSLIPS

    private void showStaff() {
        out.printf("  %-4s %-18s %-14s %-14s %-13s %s%n", "#", "Name", "Username", "Role", "Phone", "Email");
        for (User u : staffService.all(current)) {
            Employee e = staffService.details(current, u.id());
            out.printf("  %-4d %-18s %-14s %-14s %-13s %s%n",
                    u.id(), u.fullName(), u.username(), u.role().displayName(), e.phone(), e.email());
        }
    }

    private void addStaff() {
        String fullName = input.required("Full name");
        String username = input.required("Username");
        String password = input.required("Temporary password (8+ characters)");
        Role role = pick("Role", List.of(Role.values()));
        String phone = input.text("Phone (optional)");
        String email = input.text("Email (optional)");
        User u = auth.register(current, username, password, role, fullName);
        staffService.addDetails(current, u.id(), phone, email);
        out.println("  Added " + u + ".");
    }

    private void resetPassword() {
        User u = pick("Employee", staffService.all(current));
        auth.resetPassword(current, u.id(), input.required("New password (8+ characters)"));
        out.println("  Password reset for " + u.fullName() + ".");
    }

    private void payslips() {
        List<User> staff = staffService.all(current);
        out.printf("  %-18s %-9s %-6s %s%n", "Name", "Wage", "Hours", "Total pay");
        for (User u : staff) {
            Employee e = staffService.details(current, u.id());
            out.printf("  %-18s %-9s %-6d %s%n", u.fullName(), Money.format(e.wagePence()), e.hoursWorked(),
                    Money.format(e.totalPayPence()));
        }
        if (input.yes("Change a payslip")) {
            User u = pick("Employee", staff);
            int wage = input.money("Hourly wage");
            int hours = input.number("Hours worked", 0, Employee.MAX_HOURS);
            Employee e = staffService.setPay(current, u.id(), wage, hours);
            out.println("  " + u.fullName() + "'s total pay is now " + Money.format(e.totalPayPence()) + ".");
        }
    }

    // REPORTS

    private void showReports() {
        List<ReportService.MonthRow> months = reports.monthly(current);
        if (months.isEmpty()) {
            out.println("No appointment records found.");
            return;
        }
        long max = Math.max(1, months.stream().mapToLong(ReportService.MonthRow::revenuePence).max().orElse(1));
        out.println("Monthly report:");
        out.printf("  %-8s %-13s %-12s %-14s %s%n", "Month", "Appointments", "New clients", "New employees", "Revenue");
        for (ReportService.MonthRow m : months) {
            out.printf("  %-8s %-13d %-12d %-14d %-10s %s%n", m.month(), m.appointments(), m.newClients(),
                    m.newEmployees(), Money.format(m.revenuePence()), "#".repeat((int) (30 * m.revenuePence() / max)));
        }

        out.println("Bookings per treatment:");
        reports.treatmentCounts(current).forEach((name, count) -> out.printf("  %-22s %d%n", name, count));

        out.println("Completed appointments per barber:");
        reports.completedByBarber(current).forEach((name, count) -> out.printf("  %-16s %d%n", name, count));

        out.printf("Cancellation rate: %.1f%%%n", reports.cancellationRate(current) * 100);
    }

    // HELPERS

    // Lists the options with numbers and returns the one chosen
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
