package barbershop.repository;

import barbershop.model.User;

import java.util.List;
import java.util.Optional;

// The services use this interface, so the tests can swap SQLite for a simple list
public interface UserRepository {
    User save(User user);
    Optional<User> findById(int id);
    Optional<User> findByUsername(String username);
    List<User> findAll();
    List<User> findBarbers();
}
