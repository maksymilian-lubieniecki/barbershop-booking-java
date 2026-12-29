package barbershop;

import barbershop.model.OpeningHours;
import barbershop.repository.sqlite.Database;
import barbershop.repository.sqlite.SqliteAppointmentRepository;
import barbershop.repository.sqlite.SqliteClientRepository;
import barbershop.repository.sqlite.SqliteEmployeeRepository;
import barbershop.repository.sqlite.SqliteTreatmentRepository;
import barbershop.repository.sqlite.SqliteUserRepository;
import barbershop.service.AuthService;
import barbershop.service.BookingService;
import barbershop.service.ClientService;
import barbershop.service.ReportService;
import barbershop.service.StaffService;
import barbershop.ui.ConsoleApp;
import barbershop.ui.Input;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.LocalDate;

// Sets everything up and starts the menu
public final class Main {

    public static void main(String[] args) {
        String path = args.length > 0 ? args[0] : "BarberClub.db";
        Clock clock = Clock.systemDefaultZone();

        try (Database db = Database.file(path)) {
            OpeningHours hours = TextFiles.openingHours();

            var users = new SqliteUserRepository(db);
            var employees = new SqliteEmployeeRepository(db);
            var clients = new SqliteClientRepository(db);
            var treatments = new SqliteTreatmentRepository(db);
            var appointments = new SqliteAppointmentRepository(db);

            var auth = new AuthService(users);
            var bookings = new BookingService(appointments, clients, users, treatments,
                    hours, clock);
            var clientService = new ClientService(clients, appointments);
            var reports = new ReportService(appointments, users, treatments, employees);
            var staffService = new StaffService(users, employees, clock);

            if (db.isEmpty()) {
                db.allOrNothing(() -> DemoData.load(auth, users, employees, clients, treatments,
                        appointments, LocalDate.now(clock)));
                System.out.println("New database created with demo data (see README for demo logins).");
            }

            var input = new Input(new BufferedReader(new InputStreamReader(System.in, StandardCharsets.UTF_8)),
                    System.out);
            new ConsoleApp(auth, bookings, clientService, staffService, reports, users, clients, treatments,
                    input, System.out, clock).run();
        } catch (IllegalStateException e) {
            // A text file is missing or has a mistake in it
            System.out.println(e.getMessage());
        }
    }
}
