package barbershop.service;

import barbershop.model.Appointment;
import barbershop.model.AppointmentStatus;
import barbershop.model.Client;
import barbershop.model.OpeningHours;
import barbershop.model.Permission;
import barbershop.model.Treatment;
import barbershop.model.User;
import barbershop.repository.AppointmentRepository;
import barbershop.repository.ClientRepository;
import barbershop.repository.TreatmentRepository;
import barbershop.repository.UserRepository;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

// All the booking rules. The clock is passed in so the tests can pick the date and time
public class BookingService {

    public static final int SLOT_MINUTES = 15;

    private final AppointmentRepository appointments;
    private final ClientRepository clients;
    private final UserRepository users;
    private final TreatmentRepository treatments;
    private final OpeningHours openingHours;
    private final Clock clock;

    public BookingService(AppointmentRepository appointments, ClientRepository clients, UserRepository users,
                          TreatmentRepository treatments, OpeningHours openingHours, Clock clock) {
        this.appointments = appointments;
        this.clients = clients;
        this.users = users;
        this.treatments = treatments;
        this.openingHours = openingHours;
        this.clock = clock;
    }

    public Appointment book(User staff, int clientId, int barberId, int treatmentId, LocalDateTime start) {
        require(staff, Permission.BOOK_APPOINTMENTS, "book appointments");
        clients.findById(clientId)
                .orElseThrow(() -> new BookingException("No client with id " + clientId));
        return save(clientId, barberId, treatmentId, start);
    }

    // A customer booking for themselves, without signing in. Someone who has booked before is matched by email
    public Appointment bookOnline(String name, String phone, String email,
                                  int barberId, int treatmentId, LocalDateTime start) {
        if (phone == null || phone.isBlank() || email == null || email.isBlank()) {
            throw new BookingException("Please enter both a phone number and an email address");
        }
        Client client = clients.findByEmail(email).orElse(null);
        if (client == null) {
            // Check the slot first so a failed booking doesn't leave a new client behind
            Client newClient = new Client(0, name, phone, email);
            checkSlot(barberId, treatmentId, start);
            client = clients.save(newClient);
        }
        return save(client.id(), barberId, treatmentId, start);
    }

    private Appointment save(int clientId, int barberId, int treatmentId, LocalDateTime start) {
        Treatment treatment = checkSlot(barberId, treatmentId, start);
        LocalDateTime end = start.plusMinutes(treatment.durationMinutes());

        boolean clientBusy = appointments.findByClient(clientId).stream()
                .anyMatch(a -> a.isActive() && a.overlaps(start, end));
        if (clientBusy) {
            throw new BookingException("This client already has an appointment at that time");
        }
        return appointments.save(new Appointment(0, clientId, barberId, treatmentId, start,
                treatment.durationMinutes(), treatment.pricePence(), AppointmentStatus.BOOKED));
    }

    // Everything that has to be true whoever is booking. Returns the treatment so it isn't looked up twice
    private Treatment checkSlot(int barberId, int treatmentId, LocalDateTime start) {
        User barber = users.findById(barberId)
                .filter(User::isBarber)
                .orElseThrow(() -> new BookingException("No barber with id " + barberId));
        Treatment treatment = treatments.findById(treatmentId)
                .orElseThrow(() -> new BookingException("No treatment with id " + treatmentId));
        LocalDateTime end = start.plusMinutes(treatment.durationMinutes());

        // CHECK THE TIME
        if (start.getMinute() % SLOT_MINUTES != 0 || start.getSecond() != 0 || start.getNano() != 0) {
            throw new BookingException("Appointments start on the hour or at :15, :30 or :45");
        }
        if (start.isBefore(LocalDateTime.now(clock))) {
            throw new BookingException("You can't book an appointment in the past");
        }
        if (!openingHours.covers(start, end)) {
            throw new BookingException("The shop isn't open for the whole of that appointment");
        }
        // CHECK FOR DOUBLE BOOKING
        boolean barberBusy = appointments.findByBarberAndDate(barberId, start.toLocalDate()).stream()
                .anyMatch(a -> a.isActive() && a.overlaps(start, end));
        if (barberBusy) {
            throw new BookingException(barber.fullName() + " already has an appointment at that time");
        }
        return treatment;
    }

    public Appointment cancel(User staff, int appointmentId) {
        require(staff, Permission.BOOK_APPOINTMENTS, "cancel appointments");
        Appointment a = find(appointmentId);
        if (a.status() != AppointmentStatus.BOOKED) {
            throw new BookingException("Only booked appointments can be cancelled");
        }
        return appointments.save(a.withStatus(AppointmentStatus.CANCELLED));
    }

    public Appointment complete(User staff, int appointmentId) {
        require(staff, Permission.COMPLETE_APPOINTMENTS, "complete appointments");
        Appointment a = find(appointmentId);
        if (staff.isBarber() && a.barberId() != staff.id()) {
            throw new BookingException("Barbers can only complete their own appointments");
        }
        if (a.status() != AppointmentStatus.BOOKED) {
            throw new BookingException("Only booked appointments can be completed");
        }
        if (a.start().isAfter(LocalDateTime.now(clock))) {
            throw new BookingException("An appointment can't be completed before it starts");
        }
        return appointments.save(a.withStatus(AppointmentStatus.COMPLETED));
    }

    // Free start times for a barber on a day, for the chosen treatment
    public List<LocalTime> availableSlots(int barberId, int treatmentId, LocalDate date) {
        Treatment treatment = treatments.findById(treatmentId)
                .orElseThrow(() -> new BookingException("No treatment with id " + treatmentId));
        var hours = openingHours.on(date);
        if (hours.isEmpty()) {
            return List.of();
        }
        List<Appointment> booked = appointments.findByBarberAndDate(barberId, date).stream()
                .filter(Appointment::isActive)
                .toList();
        LocalDateTime now = LocalDateTime.now(clock);

        List<LocalTime> free = new ArrayList<>();
        LocalDateTime slot = date.atTime(hours.get().opens());
        LocalDateTime lastStart = date.atTime(hours.get().closes()).minusMinutes(treatment.durationMinutes());
        while (!slot.isAfter(lastStart)) {
            LocalDateTime start = slot;
            LocalDateTime end = start.plusMinutes(treatment.durationMinutes());
            boolean clash = booked.stream().anyMatch(a -> a.overlaps(start, end));
            if (!clash && !start.isBefore(now)) {
                free.add(start.toLocalTime());
            }
            slot = slot.plusMinutes(SLOT_MINUTES);
        }
        return free;
    }

    // The signed-in barber's own appointments for a day
    public List<Appointment> mySchedule(User staff, LocalDate date) {
        require(staff, Permission.VIEW_OWN_SCHEDULE, "view a barber schedule");
        return appointments.findByBarberAndDate(staff.id(), date);
    }

    public List<Appointment> day(User staff, LocalDate date) {
        require(staff, Permission.VIEW_ALL_APPOINTMENTS, "view all appointments");
        return appointments.findByDate(date);
    }

    private Appointment find(int id) {
        return appointments.findById(id)
                .orElseThrow(() -> new BookingException("No appointment with id " + id));
    }

    private static void require(User staff, Permission permission, String action) {
        if (staff == null || !staff.can(permission)) {
            throw new BookingException("You don't have permission to " + action);
        }
    }
}
