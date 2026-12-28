package barbershop.repository;

import barbershop.model.Appointment;
import barbershop.model.AppointmentStatus;
import barbershop.model.Client;
import barbershop.model.Employee;
import barbershop.model.Role;
import barbershop.model.Treatment;
import barbershop.model.User;
import barbershop.repository.sqlite.DataAccessException;
import barbershop.repository.sqlite.Database;
import barbershop.repository.sqlite.SqliteAppointmentRepository;
import barbershop.repository.sqlite.SqliteClientRepository;
import barbershop.repository.sqlite.SqliteEmployeeRepository;
import barbershop.repository.sqlite.SqliteTreatmentRepository;
import barbershop.repository.sqlite.SqliteUserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

// Checks the real SQL against a throwaway in-memory SQLite database
class SqliteRepositoryTest {

    private Database db;
    private SqliteUserRepository users;
    private SqliteClientRepository clients;
    private SqliteTreatmentRepository treatments;
    private SqliteAppointmentRepository appointments;

    @BeforeEach
    void setUp() {
        db = Database.inMemory();
        users = new SqliteUserRepository(db);
        clients = new SqliteClientRepository(db);
        treatments = new SqliteTreatmentRepository(db);
        appointments = new SqliteAppointmentRepository(db);
    }

    @AfterEach
    void tearDown() {
        db.close();
    }

    @Test
    void savesAndFindsUsers() {
        assertTrue(db.isEmpty());
        User saved = users.save(new User(0, "jack", "hash", Role.BARBER, "Jack"));
        users.save(new User(0, "owner", "hash", Role.OWNER, "Olivia"));

        assertTrue(saved.id() > 0);
        assertEquals("Jack", users.findByUsername("JACK").orElseThrow().fullName());
        assertEquals(1, users.findBarbers().size());
        assertFalse(db.isEmpty());
    }

    @Test
    void savingAnEmployeeTwiceUpdatesTheirPay() {
        var employees = new SqliteEmployeeRepository(db);
        User jack = users.save(new User(0, "jack", "hash", Role.BARBER, "Jack"));
        Employee e = employees.save(new Employee(jack.id(), "07700900105", "", LocalDate.of(2026, 12, 7), 0, 0));
        employees.save(e.withPay(1300, 40));

        assertEquals(1, employees.findAll().size());
        assertEquals(52_000, employees.findByUserId(jack.id()).orElseThrow().totalPayPence());
    }

    @Test
    void usernamesMustBeUnique() {
        users.save(new User(0, "jack", "hash", Role.BARBER, "Jack"));
        assertThrows(DataAccessException.class, () -> users.save(new User(0, "jack", "hash", Role.BARBER, "Other")));
    }

    @Test
    void searchesAndUpdatesClients() {
        Client c = clients.save(new Client(0, "Ciaran Doyle", "07700900001", "ciaran@example.com"));
        clients.save(new Client(0, "Tom Hughes", "07700900002", ""));

        assertEquals(1, clients.search("doyle").size());
        assertEquals(1, clients.search("900002").size());

        clients.save(new Client(c.id(), "Ciarán Doyle", c.phone(), c.email()));
        assertEquals("Ciarán Doyle", clients.findById(c.id()).orElseThrow().name());
    }

    @Test
    void storesAppointmentsAndFindsThemByDay() {
        User barber = users.save(new User(0, "jack", "hash", Role.BARBER, "Jack"));
        Client client = clients.save(new Client(0, "Tom", "07700900002", ""));
        Treatment cut = treatments.save(new Treatment(0, "Haircut", 30, 1500));

        LocalDateTime start = LocalDateTime.of(2026, 12, 7, 14, 30);
        Appointment a = appointments.save(new Appointment(0, client.id(), barber.id(), cut.id(), start,
                30, 1500, AppointmentStatus.BOOKED));
        appointments.save(new Appointment(0, client.id(), barber.id(), cut.id(), start.plusDays(1),
                30, 1500, AppointmentStatus.BOOKED));

        assertEquals(1, appointments.findByDate(LocalDate.of(2026, 12, 7)).size());
        assertEquals(1, appointments.findByBarberAndDate(barber.id(), LocalDate.of(2026, 12, 8)).size());

        appointments.save(a.withStatus(AppointmentStatus.CANCELLED));
        Appointment reloaded = appointments.findById(a.id()).orElseThrow();
        assertEquals(AppointmentStatus.CANCELLED, reloaded.status());
        assertEquals(start, reloaded.start());
    }

    @Test
    void cannotDeleteAClientWhoHasAppointments() {
        User barber = users.save(new User(0, "jack", "hash", Role.BARBER, "Jack"));
        Client client = clients.save(new Client(0, "Tom", "07700900002", ""));
        Treatment cut = treatments.save(new Treatment(0, "Haircut", 30, 1500));
        appointments.save(new Appointment(0, client.id(), barber.id(), cut.id(),
                LocalDateTime.of(2026, 12, 7, 10, 0), 30, 1500, AppointmentStatus.BOOKED));

        assertThrows(DataAccessException.class, () -> clients.delete(client.id()));
    }
}
