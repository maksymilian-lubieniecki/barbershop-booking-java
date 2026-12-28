package barbershop.service;

import barbershop.model.Role;
import barbershop.model.User;
import barbershop.support.InMemoryRepositories;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;

import static org.junit.jupiter.api.Assertions.*;

class StaffServiceTest {

    private StaffService staff;
    private User owner;
    private User receptionist;
    private User barber;

    @BeforeEach
    void setUp() {
        var users = new InMemoryRepositories.Users();
        owner = users.save(new User(0, "owner", "x", Role.OWNER, "Olivia"));
        receptionist = users.save(new User(0, "rachel", "x", Role.RECEPTIONIST, "Rachel"));
        barber = users.save(new User(0, "jack", "x", Role.BARBER, "Jack"));
        staff = new StaffService(users, new InMemoryRepositories.Employees(), Clock.systemUTC());
    }

    @Test
    void settingPayKeepsTheContactDetails() {
        staff.addDetails(owner, barber.id(), "07700900105", "jack@example.com");
        staff.setPay(owner, barber.id(), 1300, 40);

        assertEquals("07700900105", staff.details(owner, barber.id()).phone());
        assertEquals(52_000, staff.details(owner, barber.id()).totalPayPence());
    }

    @Test
    void receptionistsCanSeeStaffButNotChangePay() {
        assertEquals(3, staff.all(receptionist).size());
        assertThrows(BookingException.class, () -> staff.setPay(receptionist, barber.id(), 5000, 40));
    }

    @Test
    void barbersCannotSeeStaff() {
        assertThrows(BookingException.class, () -> staff.all(barber));
    }
}
