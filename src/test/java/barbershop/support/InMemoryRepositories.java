package barbershop.support;

import barbershop.model.Appointment;
import barbershop.model.Client;
import barbershop.model.Employee;
import barbershop.model.Role;
import barbershop.model.Treatment;
import barbershop.model.User;
import barbershop.repository.AppointmentRepository;
import barbershop.repository.ClientRepository;
import barbershop.repository.EmployeeRepository;
import barbershop.repository.TreatmentRepository;
import barbershop.repository.UserRepository;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

// Simple list versions of the repositories, so most tests don't need a database
public final class InMemoryRepositories {

    private InMemoryRepositories() { }

    public static class Users implements UserRepository {
        private final Map<Integer, User> data = new LinkedHashMap<>();
        private int nextId = 1;

        public User save(User u) {
            User saved = u.id() == 0 ? u.withId(nextId++) : u;
            data.put(saved.id(), saved);
            return saved;
        }
        public Optional<User> findById(int id) { return Optional.ofNullable(data.get(id)); }
        public Optional<User> findByUsername(String name) {
            return data.values().stream().filter(u -> u.username().equalsIgnoreCase(name)).findFirst();
        }
        public List<User> findAll() { return List.copyOf(data.values()); }
        public List<User> findBarbers() { return data.values().stream().filter(u -> u.role() == Role.BARBER).toList(); }
    }

    public static class Employees implements EmployeeRepository {
        private final Map<Integer, Employee> data = new LinkedHashMap<>();

        public Employee save(Employee e) {
            data.put(e.userId(), e);
            return e;
        }
        public Optional<Employee> findByUserId(int userId) { return Optional.ofNullable(data.get(userId)); }
        public List<Employee> findAll() { return List.copyOf(data.values()); }
    }

    public static class Clients implements ClientRepository {
        private final Map<Integer, Client> data = new LinkedHashMap<>();
        private int nextId = 1;

        public Client save(Client c) {
            Client saved = c.id() == 0 ? c.withId(nextId++) : c;
            data.put(saved.id(), saved);
            return saved;
        }
        public Optional<Client> findById(int id) { return Optional.ofNullable(data.get(id)); }
        public Optional<Client> findByEmail(String email) {
            return data.values().stream().filter(c -> c.email().equalsIgnoreCase(email.strip())).findFirst();
        }
        public List<Client> findAll() { return List.copyOf(data.values()); }
        public List<Client> search(String text) {
            String t = text.toLowerCase();
            return data.values().stream()
                    .filter(c -> (c.name() + c.phone() + c.email()).toLowerCase().contains(t)).toList();
        }
        public void delete(int id) { data.remove(id); }
    }

    public static class Treatments implements TreatmentRepository {
        private final Map<Integer, Treatment> data = new LinkedHashMap<>();
        private int nextId = 1;

        public Treatment save(Treatment t) {
            Treatment saved = t.id() == 0 ? new Treatment(nextId++, t.name(), t.durationMinutes(), t.pricePence()) : t;
            data.put(saved.id(), saved);
            return saved;
        }
        public Optional<Treatment> findById(int id) { return Optional.ofNullable(data.get(id)); }
        public List<Treatment> findAll() { return List.copyOf(data.values()); }
    }

    public static class Appointments implements AppointmentRepository {
        private final Map<Integer, Appointment> data = new LinkedHashMap<>();
        private int nextId = 1;

        public Appointment save(Appointment a) {
            Appointment saved = a.id() == 0 ? a.withId(nextId++) : a;
            data.put(saved.id(), saved);
            return saved;
        }
        public Optional<Appointment> findById(int id) { return Optional.ofNullable(data.get(id)); }
        public List<Appointment> findAll() { return sorted(new ArrayList<>(data.values())); }
        public List<Appointment> findByDate(LocalDate date) {
            return sorted(data.values().stream().filter(a -> a.start().toLocalDate().equals(date)).toList());
        }
        public List<Appointment> findByBarberAndDate(int barberId, LocalDate date) {
            return findByDate(date).stream().filter(a -> a.barberId() == barberId).toList();
        }
        public List<Appointment> findByClient(int clientId) {
            return sorted(data.values().stream().filter(a -> a.clientId() == clientId).toList());
        }
        private static List<Appointment> sorted(List<Appointment> list) {
            return list.stream().sorted(Comparator.comparing(Appointment::start)).toList();
        }
    }
}
