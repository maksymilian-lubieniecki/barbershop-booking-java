package io.github.maksymilianlubieniecki.barbershop.service;

import io.github.maksymilianlubieniecki.barbershop.model.Role;
import io.github.maksymilianlubieniecki.barbershop.model.User;
import io.github.maksymilianlubieniecki.barbershop.support.InMemoryRepositories;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AuthServiceTest {

    private InMemoryRepositories.Users users;
    private AuthService auth;
    private User owner;

    @BeforeEach
    void setUp() {
        users = new InMemoryRepositories.Users();
        auth = new AuthService(users);
        owner = auth.createAccount("owner", "correct-horse", Role.OWNER, "Olivia Owner");
    }

    @Test
    void passwordsAreHashedNotStored() {
        User stored = users.findByUsername("owner").orElseThrow();
        assertNotEquals("correct-horse", stored.passwordHash());
        assertTrue(stored.passwordHash().startsWith("$2a$"));
    }

    @Test
    void logsInWithTheRightPassword() {
        assertEquals(owner.id(), auth.login("owner", "correct-horse").id());
    }

    @Test
    void usernamesAreNotCaseSensitive() {
        assertEquals(owner.id(), auth.login("OWNER", "correct-horse").id());
    }

    @Test
    void wrongPasswordAndUnknownUserGiveTheSameMessage() {
        var wrongPassword = assertThrows(AuthException.class, () -> auth.login("owner", "nope-nope"));
        var unknownUser = assertThrows(AuthException.class, () -> auth.login("nobody", "correct-horse"));
        assertEquals(wrongPassword.getMessage(), unknownUser.getMessage());
    }

    @Test
    void rejectsShortPasswordsAndDuplicateUsernames() {
        assertThrows(AuthException.class, () -> auth.createAccount("jack", "short", Role.BARBER, "Jack"));
        assertThrows(AuthException.class, () -> auth.createAccount("Owner", "long-enough", Role.BARBER, "Jack"));
    }

    @Test
    void onlyStaffManagersCanRegisterAndOnlyTheOwnerCanCreateOwners() {
        User barber = auth.createAccount("jack", "barber123", Role.BARBER, "Jack");
        User admin = auth.createAccount("adam", "admin1234", Role.ADMINISTRATOR, "Adam");

        assertThrows(AuthException.class, () -> auth.register(barber, "sam", "barber123", Role.BARBER, "Sam"));
        assertThrows(AuthException.class, () -> auth.register(admin, "boss2", "owner1234", Role.OWNER, "Boss"));
        assertDoesNotThrow(() -> auth.register(admin, "sam", "barber123", Role.BARBER, "Sam"));
    }
}
