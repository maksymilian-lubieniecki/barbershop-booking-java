package barbershop.service;

import barbershop.model.Employee;
import barbershop.model.Permission;
import barbershop.model.User;
import barbershop.repository.EmployeeRepository;
import barbershop.repository.UserRepository;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

// Employee records and payslips
public class StaffService {

    private final UserRepository users;
    private final EmployeeRepository employees;
    private final Clock clock;

    public StaffService(UserRepository users, EmployeeRepository employees, Clock clock) {
        this.users = users;
        this.employees = employees;
        this.clock = clock;
    }

    public List<User> all(User staff) {
        require(staff, Permission.VIEW_STAFF, "view staff");
        return users.findAll();
    }

    // Accounts made before any details were saved get an empty record
    public Employee details(User staff, int userId) {
        require(staff, Permission.VIEW_STAFF, "view staff");
        return employees.findByUserId(userId)
                .orElseGet(() -> new Employee(userId, "", "", LocalDate.now(clock), 0, 0));
    }

    public Employee addDetails(User staff, int userId, String phone, String email) {
        require(staff, Permission.MANAGE_STAFF, "manage staff");
        return employees.save(new Employee(userId, phone, email, LocalDate.now(clock), 0, 0));
    }

    public Employee setPay(User staff, int userId, int wagePence, int hoursWorked) {
        require(staff, Permission.MANAGE_PAYSLIPS, "change payslips");
        if (users.findById(userId).isEmpty()) {
            throw new BookingException("No member of staff with id " + userId);
        }
        return employees.save(details(staff, userId).withPay(wagePence, hoursWorked));
    }

    private static void require(User staff, Permission permission, String action) {
        if (staff == null || !staff.can(permission)) {
            throw new BookingException("You don't have permission to " + action);
        }
    }
}
