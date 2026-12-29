package barbershop;

import barbershop.model.Appointment;
import barbershop.model.AppointmentStatus;
import barbershop.model.Client;
import barbershop.model.Treatment;
import barbershop.model.User;
import barbershop.repository.AppointmentRepository;
import barbershop.repository.ClientRepository;
import barbershop.repository.EmployeeRepository;
import barbershop.repository.TreatmentRepository;
import barbershop.repository.UserRepository;
import barbershop.service.AuthService;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.List;

// Fills a new database from the text files, then adds made-up appointments
final class DemoData {

    private DemoData() { }

    static void load(AuthService auth, UserRepository users, EmployeeRepository employees,
                     ClientRepository clients, TreatmentRepository treatments,
                     AppointmentRepository appointments, LocalDate today) {
        TextFiles.createStaff(auth, employees, today.minusMonths(3));
        List<User> barbers = users.findBarbers();

        List<Treatment> menu = new ArrayList<>();
        for (Treatment t : TextFiles.treatments()) {
            menu.add(treatments.save(t));
        }
        List<Client> people = new ArrayList<>();
        for (Client c : TextFiles.clients()) {
            people.add(clients.save(c));
        }
        if (barbers.isEmpty() || menu.isEmpty() || people.isEmpty()) {
            return;
        }

        // Three months of past appointments so the reports have data, plus the next week
        LocalDate day = today.minusMonths(3).with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        int n = 0;
        while (day.isBefore(today.plusDays(7))) {
            if (day.getDayOfWeek() != DayOfWeek.SUNDAY) {
                for (int hour = 10; hour <= 14; hour += 2) {
                    Client client = people.get(n % people.size());
                    Treatment t = menu.get(n % menu.size());
                    User barber = barbers.get(n % barbers.size());
                    AppointmentStatus status = AppointmentStatus.COMPLETED;
                    if (!day.isBefore(today)) {
                        status = AppointmentStatus.BOOKED;
                    } else if (n % 11 == 0) {
                        status = AppointmentStatus.CANCELLED;
                    }
                    appointments.save(new Appointment(0, client.id(), barber.id(), t.id(), day.atTime(hour, 0),
                            t.durationMinutes(), t.pricePence(), status));
                    n++;
                }
            }
            day = day.plusDays(1);
        }
    }
}
