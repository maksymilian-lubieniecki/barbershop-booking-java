package barbershop.service;

import barbershop.model.Appointment;
import barbershop.model.AppointmentStatus;
import barbershop.model.Client;
import barbershop.model.OpeningHours;
import barbershop.model.Role;
import barbershop.model.Treatment;
import barbershop.model.User;
import barbershop.support.InMemoryRepositories;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.DayOfWeek;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class BookingServiceTest {

    // "Now" is fixed at Monday 7 December 2026, 08:00, so the tests give the same result every day
    private static final ZoneId ZONE = ZoneId.of("Europe/London");
    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 7, 8, 0);
    private static final LocalDate MONDAY = NOW.toLocalDate();

    private InMemoryRepositories.Appointments appointments;
    private InMemoryRepositories.Clients clients;
    private BookingService service;
    private User receptionist;
    private User barber;
    private User otherBarber;
    private Client client;
    private Client otherClient;
    private Treatment haircut;  // 30 minutes
    private Treatment fade;     // 45 minutes

    @BeforeEach
    void setUp() {
        var users = new InMemoryRepositories.Users();
        clients = new InMemoryRepositories.Clients();
        var treatments = new InMemoryRepositories.Treatments();
        appointments = new InMemoryRepositories.Appointments();

        receptionist = users.save(new User(0, "rachel", "x", Role.RECEPTIONIST, "Rachel"));
        barber = users.save(new User(0, "jack", "x", Role.BARBER, "Jack"));
        otherBarber = users.save(new User(0, "sam", "x", Role.BARBER, "Sam"));
        client = clients.save(new Client(0, "Ciaran", "07700900001", ""));
        otherClient = clients.save(new Client(0, "Tom", "07700900002", ""));
        haircut = treatments.save(new Treatment(0, "Haircut", 30, 1500));
        fade = treatments.save(new Treatment(0, "Skin fade", 45, 2000));

        Clock clock = Clock.fixed(NOW.atZone(ZONE).toInstant(), ZONE);
        service = new BookingService(appointments, clients, users, treatments, standardHours(), clock);
    }

    private Appointment bookAt(int hour, int minute) {
        return service.book(receptionist, client.id(), barber.id(), haircut.id(), MONDAY.atTime(hour, minute));
    }

    @Test
    void booksAValidAppointmentAndCopiesThePrice() {
        Appointment a = bookAt(10, 0);

        assertEquals(AppointmentStatus.BOOKED, a.status());
        assertEquals(1500, a.pricePence());
        assertEquals(LocalDateTime.of(2026, 12, 7, 10, 30), a.end());
        assertEquals(1, appointments.findAll().size());
    }

    @Test
    void rejectsADoubleBookedBarber() {
        bookAt(10, 0);
        var e = assertThrows(BookingException.class, () ->
                service.book(receptionist, otherClient.id(), barber.id(), fade.id(), MONDAY.atTime(10, 15)));
        assertTrue(e.getMessage().contains("already has an appointment"));
    }

    @Test
    @DisplayName("Back-to-back appointments are allowed")
    void allowsBackToBack() {
        bookAt(10, 0);
        assertDoesNotThrow(() ->
                service.book(receptionist, otherClient.id(), barber.id(), haircut.id(), MONDAY.atTime(10, 30)));
    }

    @Test
    void sameTimeWithADifferentBarberIsFine() {
        bookAt(10, 0);
        assertDoesNotThrow(() ->
                service.book(receptionist, otherClient.id(), otherBarber.id(), haircut.id(), MONDAY.atTime(10, 0)));
    }

    @Test
    void rejectsAClientBookedWithTwoBarbersAtOnce() {
        bookAt(10, 0);
        assertThrows(BookingException.class, () ->
                service.book(receptionist, client.id(), otherBarber.id(), haircut.id(), MONDAY.atTime(10, 0)));
    }

    @Test
    void aCancelledAppointmentFreesTheSlot() {
        Appointment a = bookAt(10, 0);
        service.cancel(receptionist, a.id());
        assertDoesNotThrow(() -> bookAt(10, 0));
    }

    @Test
    void rejectsTimesInThePast() {
        assertThrows(BookingException.class, () ->
                service.book(receptionist, client.id(), barber.id(), haircut.id(), MONDAY.minusDays(2).atTime(10, 0)));
    }

    @Test
    void rejectsAppointmentsOutsideOpeningHours() {
        assertThrows(BookingException.class, () -> bookAt(8, 30));   // before opening
        assertThrows(BookingException.class, () -> bookAt(17, 45));  // would finish at 18:15
        LocalDateTime sunday = MONDAY.plusDays(6).atTime(11, 0);
        assertThrows(BookingException.class, () ->
                service.book(receptionist, client.id(), barber.id(), haircut.id(), sunday));
    }

    @Test
    void rejectsTimesThatAreNotOnA15MinuteSlot() {
        assertThrows(BookingException.class, () -> bookAt(10, 10));
    }

    @Test
    void someoneNotSignedInCannotUseTheStaffBooking() {
        assertThrows(BookingException.class, () ->
                service.book(null, client.id(), barber.id(), haircut.id(), MONDAY.atTime(10, 0)));
    }

    @Test
    void customersCanBookOnline() {
        Appointment a = service.bookOnline("Aoife Kelly", "07700900003", "aoife@example.com",
                barber.id(), haircut.id(), MONDAY.atTime(10, 0));
        assertEquals("Aoife Kelly", clients.findById(a.clientId()).orElseThrow().name());
    }

    @Test
    void aReturningCustomerIsNotAddedTwice() {
        Appointment first = service.bookOnline("Aoife Kelly", "07700900003", "aoife@example.com",
                barber.id(), haircut.id(), MONDAY.atTime(10, 0));
        Appointment second = service.bookOnline("Aoife Kelly", "07700900003", "Aoife@Example.com",
                barber.id(), haircut.id(), MONDAY.atTime(11, 0));
        assertEquals(first.clientId(), second.clientId());
    }

    @Test
    void aFailedOnlineBookingDoesNotSaveTheClient() {
        bookAt(10, 0);
        int before = clients.findAll().size();
        assertThrows(BookingException.class, () -> service.bookOnline("Aoife Kelly", "07700900003",
                "aoife@example.com", barber.id(), haircut.id(), MONDAY.atTime(10, 0)));
        assertEquals(before, clients.findAll().size());
    }

    @Test
    void barbersCanOnlyCompleteTheirOwnAppointments() {
        Appointment a = service.book(receptionist, client.id(), barber.id(), haircut.id(), MONDAY.atTime(9, 0));
        // Pretend it's now 09:30 by completing it with a service whose clock is later
        var later = laterService(MONDAY.atTime(9, 30));
        assertThrows(BookingException.class, () -> later.complete(otherBarber, a.id()));
        assertEquals(AppointmentStatus.COMPLETED, later.complete(barber, a.id()).status());
    }

    @Test
    void cannotCompleteAnAppointmentBeforeItStarts() {
        Appointment a = bookAt(15, 0);
        assertThrows(BookingException.class, () -> service.complete(barber, a.id()));
    }

    @Test
    void availableSlotsSkipBookedTimes() {
        bookAt(9, 0);  // 09:00–09:30
        List<LocalTime> slots = service.availableSlots(barber.id(), haircut.id(), MONDAY);

        assertFalse(slots.contains(LocalTime.of(9, 0)));
        assertFalse(slots.contains(LocalTime.of(9, 15)));
        assertTrue(slots.contains(LocalTime.of(9, 30)));
        assertEquals(LocalTime.of(17, 30), slots.getLast());  // last 30-minute slot before 18:00 close
    }

    @Test
    void noSlotsOnASunday() {
        assertTrue(service.availableSlots(barber.id(), haircut.id(), MONDAY.plusDays(6)).isEmpty());
    }

    @Test
    void myScheduleShowsOnlyYourOwnAppointments() {
        bookAt(10, 0);
        assertEquals(1, service.mySchedule(barber, MONDAY).size());
        assertTrue(service.mySchedule(otherBarber, MONDAY).isEmpty());
        assertThrows(BookingException.class, () -> service.mySchedule(receptionist, MONDAY));
    }

    // Same data, but with the clock moved on
    private BookingService laterService(LocalDateTime now) {
        var users = new InMemoryRepositories.Users();
        users.save(receptionist);
        users.save(barber);
        users.save(otherBarber);
        var clients = new InMemoryRepositories.Clients();
        clients.save(client);
        var treatments = new InMemoryRepositories.Treatments();
        treatments.save(haircut);
        Clock clock = Clock.fixed(now.atZone(ZONE).toInstant(), ZONE);
        return new BookingService(appointments, clients, users, treatments, standardHours(), clock);
    }

    // Monday to Friday 09:00-18:00, Saturday 09:00-17:00, closed on Sunday
    private static OpeningHours standardHours() {
        var weekday = new OpeningHours.Hours(LocalTime.of(9, 0), LocalTime.of(18, 0));
        var saturday = new OpeningHours.Hours(LocalTime.of(9, 0), LocalTime.of(17, 0));
        return new OpeningHours(Map.of(
                DayOfWeek.MONDAY, weekday,
                DayOfWeek.TUESDAY, weekday,
                DayOfWeek.WEDNESDAY, weekday,
                DayOfWeek.THURSDAY, weekday,
                DayOfWeek.FRIDAY, weekday,
                DayOfWeek.SATURDAY, saturday));
    }
}
