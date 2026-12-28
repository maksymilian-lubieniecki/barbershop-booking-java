package barbershop.model;

import java.time.LocalDate;
import java.util.Objects;

// Contact and pay details for a member of staff. The login is kept separately in User
public record Employee(int userId, String phone, String email, LocalDate dateMade,
                       int wagePence, int hoursWorked) {

    public static final int MAX_WAGE_PENCE = 100_000;
    public static final int MAX_HOURS = 99;

    public Employee {
        phone = phone == null ? "" : phone.strip();
        email = email == null ? "" : email.strip();
        Objects.requireNonNull(dateMade, "dateMade");
        if (wagePence < 0 || wagePence > MAX_WAGE_PENCE) {
            throw new IllegalArgumentException("Wage must be between £0.00 and £1000.00");
        }
        if (hoursWorked < 0 || hoursWorked > MAX_HOURS) {
            throw new IllegalArgumentException("Hours worked must be between 0 and 99");
        }
    }

    public long totalPayPence() {
        return (long) wagePence * hoursWorked;
    }

    public Employee withPay(int newWagePence, int newHoursWorked) {
        return new Employee(userId, phone, email, dateMade, newWagePence, newHoursWorked);
    }
}
