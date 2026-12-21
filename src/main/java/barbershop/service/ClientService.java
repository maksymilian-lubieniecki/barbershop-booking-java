package barbershop.service;

import barbershop.model.Appointment;
import barbershop.model.Client;
import barbershop.model.Permission;
import barbershop.model.User;
import barbershop.repository.AppointmentRepository;
import barbershop.repository.ClientRepository;

import java.util.List;

// Adding, editing, searching and removing clients, with permission checks
public class ClientService {

    private final ClientRepository clients;
    private final AppointmentRepository appointments;

    public ClientService(ClientRepository clients, AppointmentRepository appointments) {
        this.clients = clients;
        this.appointments = appointments;
    }

    public Client add(User staff, String name, String phone, String email) {
        require(staff);
        return clients.save(new Client(0, name, phone, email));
    }

    public Client update(User staff, Client client) {
        require(staff);
        if (clients.findById(client.id()).isEmpty()) {
            throw new BookingException("No client with id " + client.id());
        }
        return clients.save(client);
    }

    public List<Client> search(User staff, String text) {
        require(staff);
        return text == null || text.isBlank() ? clients.findAll() : clients.search(text);
    }

    // Clients with appointment history are kept, so past records and reports stay correct
    public void delete(User staff, int clientId) {
        require(staff);
        List<Appointment> history = appointments.findByClient(clientId);
        if (!history.isEmpty()) {
            throw new BookingException("This client has " + history.size()
                    + " appointment(s) on record, so they can't be deleted");
        }
        clients.delete(clientId);
    }

    private static void require(User staff) {
        if (staff == null || !staff.can(Permission.MANAGE_CLIENTS)) {
            throw new BookingException("You don't have permission to manage clients");
        }
    }
}
