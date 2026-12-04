package io.github.maksymilianlubieniecki.barbershop.repository;

import io.github.maksymilianlubieniecki.barbershop.model.User;

import java.util.List;
import java.util.Optional;

/**
 * Where users are stored. The services only know this interface, not SQLite,
 * so the tests can swap in a simple in-memory version.
 */
public interface UserRepository {
    User save(User user);
    Optional<User> findById(int id);
    Optional<User> findByUsername(String username);
    List<User> findAll();
    List<User> findBarbers();
}
