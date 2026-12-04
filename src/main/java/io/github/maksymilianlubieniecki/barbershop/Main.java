package io.github.maksymilianlubieniecki.barbershop;

import io.github.maksymilianlubieniecki.barbershop.model.OpeningHours;
import io.github.maksymilianlubieniecki.barbershop.repository.sqlite.Database;
import io.github.maksymilianlubieniecki.barbershop.repository.sqlite.SqliteAppointmentRepository;
import io.github.maksymilianlubieniecki.barbershop.repository.sqlite.SqliteClientRepository;
import io.github.maksymilianlubieniecki.barbershop.repository.sqlite.SqliteTreatmentRepository;
import io.github.maksymilianlubieniecki.barbershop.repository.sqlite.SqliteUserRepository;
import io.github.maksymilianlubieniecki.barbershop.service.AuthService;
import io.github.maksymilianlubieniecki.barbershop.service.BookingService;
import io.github.maksymilianlubieniecki.barbershop.service.ClientService;
import io.github.maksymilianlubieniecki.barbershop.service.ReportService;
import io.github.maksymilianlubieniecki.barbershop.ui.ConsoleApp;
import io.github.maksymilianlubieniecki.barbershop.ui.Input;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.LocalDate;

/**
 * Wires everything together: database → repositories → services → user interface.
 * This is the only class that knows which concrete classes are used.
 */
public final class Main {

    public static void main(String[] args) {
        String path = args.length > 0 ? args[0] : "barbershop.db";
        Clock clock = Clock.systemDefaultZone();

        try (Database db = Database.file(path)) {
            var users = new SqliteUserRepository(db);
            var clients = new SqliteClientRepository(db);
            var treatments = new SqliteTreatmentRepository(db);
            var appointments = new SqliteAppointmentRepository(db);

            var auth = new AuthService(users);
            var bookings = new BookingService(appointments, clients, users, treatments,
                    OpeningHours.standard(), clock);
            var clientService = new ClientService(clients, appointments);
            var reports = new ReportService(appointments, users);

            if (db.isEmpty()) {
                DemoData.load(auth, clients, treatments, appointments, LocalDate.now(clock));
                System.out.println("New database created with demo data (see README for demo logins).");
            }

            var input = new Input(new BufferedReader(new InputStreamReader(System.in, StandardCharsets.UTF_8)),
                    System.out);
            new ConsoleApp(auth, bookings, clientService, reports, users, clients, treatments,
                    input, System.out, clock).run();
        }
    }
}
