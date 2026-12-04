package io.github.maksymilianlubieniecki.barbershop;

import io.github.maksymilianlubieniecki.barbershop.model.Appointment;
import io.github.maksymilianlubieniecki.barbershop.model.AppointmentStatus;
import io.github.maksymilianlubieniecki.barbershop.model.Client;
import io.github.maksymilianlubieniecki.barbershop.model.Role;
import io.github.maksymilianlubieniecki.barbershop.model.Treatment;
import io.github.maksymilianlubieniecki.barbershop.model.User;
import io.github.maksymilianlubieniecki.barbershop.repository.AppointmentRepository;
import io.github.maksymilianlubieniecki.barbershop.repository.ClientRepository;
import io.github.maksymilianlubieniecki.barbershop.repository.TreatmentRepository;
import io.github.maksymilianlubieniecki.barbershop.service.AuthService;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.List;

/** Fills an empty database with made-up staff, clients, treatments and past appointments. */
final class DemoData {

    private DemoData() { }

    static void load(AuthService auth, ClientRepository clients, TreatmentRepository treatments,
                     AppointmentRepository appointments, LocalDate today) {
        auth.createAccount("owner", "owner123", Role.OWNER, "Olivia Owner");
        auth.createAccount("admin", "admin123", Role.ADMINISTRATOR, "Adam Admin");
        auth.createAccount("reception", "reception123", Role.RECEPTIONIST, "Rachel Reception");
        User jack = auth.createAccount("jack", "barber123", Role.BARBER, "Jack Fadeson");
        User sam = auth.createAccount("sam", "barber123", Role.BARBER, "Sam Clipper");

        Treatment cut = treatments.save(new Treatment(0, "Haircut", 30, 1500));
        Treatment fade = treatments.save(new Treatment(0, "Skin fade", 45, 2000));
        Treatment beard = treatments.save(new Treatment(0, "Beard trim", 15, 800));
        Treatment combo = treatments.save(new Treatment(0, "Cut and beard", 60, 2500));

        List<Client> people = List.of(
                clients.save(new Client(0, "Ciaran Doyle", "07700900001", "ciaran@example.com")),
                clients.save(new Client(0, "Tom Hughes", "07700900002", "")),
                clients.save(new Client(0, "Aoife Kelly", "", "aoife@example.com")),
                clients.save(new Client(0, "Daniel Wright", "07700900004", "dan.w@example.com")),
                clients.save(new Client(0, "Mateusz Nowak", "07700900005", "")));

        // Past appointments over the last three months (so reports have data), plus bookings for the next week
        List<Treatment> menu = List.of(cut, fade, beard, combo);
        LocalDate monday = today.minusMonths(3).with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        int n = 0;
        for (LocalDate day = monday; day.isBefore(today.plusDays(7)); day = day.plusDays(1)) {
            if (day.getDayOfWeek() == DayOfWeek.SUNDAY) {
                continue;
            }
            for (int hour = 10; hour <= 15; hour += 2, n++) {
                Treatment t = menu.get(n % menu.size());
                User barber = n % 3 == 0 ? sam : jack;
                AppointmentStatus status;
                if (!day.isBefore(today)) {
                    status = AppointmentStatus.BOOKED;
                } else {
                    status = n % 11 == 0 ? AppointmentStatus.CANCELLED : AppointmentStatus.COMPLETED;
                }
                appointments.save(new Appointment(0, people.get(n % people.size()).id(), barber.id(), t.id(),
                        day.atTime(hour, 0), t.durationMinutes(), t.pricePence(), status));
            }
        }
    }
}
