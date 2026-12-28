package barbershop.service;

import barbershop.model.Role;
import barbershop.model.User;
import barbershop.support.InMemoryRepositories;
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
    void onlyStaffManagersCanRegisterAndThereIsOneOwner() {
        User barber = auth.createAccount("jack", "barber123", Role.BARBER, "Jack");
        User admin = auth.createAccount("adam", "admin1234", Role.ADMINISTRATOR, "Adam");

        assertThrows(AuthException.class, () -> auth.register(barber, "sam", "barber123", Role.BARBER, "Sam"));
        assertThrows(AuthException.class, () -> auth.register(admin, "boss2", "owner1234", Role.OWNER, "Boss"));
        assertThrows(AuthException.class, () -> auth.register(owner, "boss2", "owner1234", Role.OWNER, "Boss"));
        assertDoesNotThrow(() -> auth.register(admin, "sam", "barber123", Role.BARBER, "Sam"));
    }

    @Test
    void resettingAPasswordReplacesTheOldOne() {
        User jack = auth.createAccount("jack", "barber123", Role.BARBER, "Jack");
        auth.resetPassword(owner, jack.id(), "new-password");

        assertThrows(AuthException.class, () -> auth.login("jack", "barber123"));
        assertEquals(jack.id(), auth.login("jack", "new-password").id());
    }

    @Test
    void onlyTheOwnerCanResetTheOwnersPassword() {
        User admin = auth.createAccount("adam", "admin1234", Role.ADMINISTRATOR, "Adam");
        assertThrows(AuthException.class, () -> auth.resetPassword(admin, owner.id(), "new-password"));
    }
}
