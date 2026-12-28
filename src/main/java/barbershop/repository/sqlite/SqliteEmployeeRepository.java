package barbershop.repository.sqlite;

import barbershop.model.Employee;
import barbershop.repository.EmployeeRepository;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class SqliteEmployeeRepository implements EmployeeRepository {

    private final Database db;

    public SqliteEmployeeRepository(Database db) {
        this.db = db;
    }

    @Override
    public Employee save(Employee e) {
        String sql = """
                INSERT INTO employees (user_id, phone, email, date_made, wage_pence, hours_worked)
                VALUES (?, ?, ?, ?, ?, ?)
                ON CONFLICT (user_id) DO UPDATE SET phone = excluded.phone, email = excluded.email,
                  date_made = excluded.date_made, wage_pence = excluded.wage_pence,
                  hours_worked = excluded.hours_worked""";
        try (PreparedStatement ps = db.connection().prepareStatement(sql)) {
            ps.setInt(1, e.userId());
            ps.setString(2, e.phone());
            ps.setString(3, e.email());
            ps.setString(4, e.dateMade().toString());
            ps.setInt(5, e.wagePence());
            ps.setInt(6, e.hoursWorked());
            ps.executeUpdate();
            return e;
        } catch (SQLException ex) {
            throw new DataAccessException("Could not save employee " + e.userId(), ex);
        }
    }

    @Override
    public Optional<Employee> findByUserId(int userId) {
        return query("SELECT * FROM employees WHERE user_id = ?", userId).stream().findFirst();
    }

    @Override
    public List<Employee> findAll() {
        return query("SELECT * FROM employees ORDER BY user_id");
    }

    private List<Employee> query(String sql, Object... params) {
        try (PreparedStatement ps = db.connection().prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) {
                ps.setObject(i + 1, params[i]);
            }
            try (ResultSet rs = ps.executeQuery()) {
                List<Employee> employees = new ArrayList<>();
                while (rs.next()) {
                    employees.add(new Employee(rs.getInt("user_id"), rs.getString("phone"), rs.getString("email"),
                            LocalDate.parse(rs.getString("date_made")),
                            rs.getInt("wage_pence"), rs.getInt("hours_worked")));
                }
                return employees;
            }
        } catch (SQLException ex) {
            throw new DataAccessException("Could not read employees", ex);
        }
    }
}
