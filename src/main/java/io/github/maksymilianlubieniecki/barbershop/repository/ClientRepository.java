package io.github.maksymilianlubieniecki.barbershop.repository;

import io.github.maksymilianlubieniecki.barbershop.model.Client;

import java.util.List;
import java.util.Optional;

public interface ClientRepository {
    /** Inserts a new client (id 0) or updates an existing one. */
    Client save(Client client);
    Optional<Client> findById(int id);
    List<Client> findAll();
    /** Case-insensitive search on name, phone or email. */
    List<Client> search(String text);
    void delete(int id);
}
