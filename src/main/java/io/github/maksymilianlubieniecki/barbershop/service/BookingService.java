package io.github.maksymilianlubieniecki.barbershop.service;

import io.github.maksymilianlubieniecki.barbershop.model.Appointment;
import io.github.maksymilianlubieniecki.barbershop.model.AppointmentStatus;
import io.github.maksymilianlubieniecki.barbershop.model.OpeningHours;
import io.github.maksymilianlubieniecki.barbershop.model.Permission;
import io.github.maksymilianlubieniecki.barbershop.model.Treatment;
import io.github.maksymilianlubieniecki.barbershop.model.User;
import io.github.maksymilianlubieniecki.barbershop.repository.AppointmentRepository;
import io.github.maksymilianlubieniecki.barbershop.repository.ClientRepository;
import io.github.maksymilianlubieniecki.barbershop.repository.TreatmentRepository;
import io.github.maksymilianlubieniecki.barbershop.repository.UserRepository;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

/**
 * All the booking rules live here, separate from the database and the user interface:
 * <ul>
 *   <li>appointments start on a 15-minute slot and can't be in the past</li>
 *   <li>the whole appointment must fit inside opening hours</li>
 *   <li>a barber can't be double-booked, and neither can a client</li>
 *   <li>only staff with the right permission can book, cancel or complete</li>
 * </ul>
 * The {@link Clock} is passed in so tests can pretend it's any date and time.
 */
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
        User barber = users.findById(barberId)
                .filter(User::isBarber)
                .orElseThrow(() -> new BookingException("No barber with id " + barberId));
        Treatment treatment = treatments.findById(treatmentId)
                .orElseThrow(() -> new BookingException("No treatment with id " + treatmentId));

        LocalDateTime end = start.plusMinutes(treatment.durationMinutes());

        if (start.getMinute() % SLOT_MINUTES != 0 || start.getSecond() != 0 || start.getNano() != 0) {
            throw new BookingException("Appointments start on the hour or at :15, :30 or :45");
        }
        if (start.isBefore(LocalDateTime.now(clock))) {
            throw new BookingException("You can't book an appointment in the past");
        }
        if (!openingHours.covers(start, end)) {
            throw new BookingException("The shop isn't open for the whole of that appointment");
        }
        boolean barberBusy = appointments.findByBarberAndDate(barberId, start.toLocalDate()).stream()
                .anyMatch(a -> a.isActive() && a.overlaps(start, end));
        if (barberBusy) {
            throw new BookingException(barber.fullName() + " already has an appointment at that time");
        }
        boolean clientBusy = appointments.findByClient(clientId).stream()
                .anyMatch(a -> a.isActive() && a.overlaps(start, end));
        if (clientBusy) {
            throw new BookingException("This client already has an appointment at that time");
        }

        Appointment appointment = new Appointment(0, clientId, barberId, treatmentId, start,
                treatment.durationMinutes(), treatment.pricePence(), AppointmentStatus.BOOKED);
        return appointments.save(appointment);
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

    /** Free start times for a barber on a day, for the chosen treatment. */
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

    /** A barber sees only their own day; reception and managers can see anyone's. */
    public List<Appointment> schedule(User staff, int barberId, LocalDate date) {
        boolean ownSchedule = staff.id() == barberId && staff.can(Permission.VIEW_OWN_SCHEDULE);
        if (!ownSchedule) {
            require(staff, Permission.VIEW_ALL_APPOINTMENTS, "view other barbers' appointments");
        }
        return appointments.findByBarberAndDate(barberId, date);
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
