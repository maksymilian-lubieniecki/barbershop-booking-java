package barbershop.repository;

import barbershop.model.Employee;

import java.util.List;
import java.util.Optional;

public interface EmployeeRepository {
    // Adds the details for a user, or replaces the ones already saved
    Employee save(Employee employee);
    Optional<Employee> findByUserId(int userId);
    List<Employee> findAll();
}
