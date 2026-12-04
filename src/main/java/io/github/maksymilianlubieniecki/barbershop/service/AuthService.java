package io.github.maksymilianlubieniecki.barbershop.service;

import io.github.maksymilianlubieniecki.barbershop.model.Permission;
import io.github.maksymilianlubieniecki.barbershop.model.Role;
import io.github.maksymilianlubieniecki.barbershop.model.User;
import io.github.maksymilianlubieniecki.barbershop.repository.UserRepository;
import org.mindrot.jbcrypt.BCrypt;

/** Signing in and adding staff accounts. Passwords are hashed with bcrypt and never stored as plain text. */
public class AuthService {

    public static final int MIN_PASSWORD_LENGTH = 8;

    private final UserRepository users;

    public AuthService(UserRepository users) {
        this.users = users;
    }

    /**
     * Returns the user if the username and password match.
     * The error message is the same whether the username or the password was wrong,
     * so the app doesn't reveal which usernames exist.
     */
    public User login(String username, String password) {
        return users.findByUsername(username.strip())
                .filter(u -> BCrypt.checkpw(password, u.passwordHash()))
                .orElseThrow(() -> new AuthException("Incorrect username or password"));
    }

    /** Adds a new member of staff. Only users with MANAGE_STAFF may do this. */
    public User register(User currentUser, String username, String password, Role role, String fullName) {
        if (currentUser == null || !currentUser.can(Permission.MANAGE_STAFF)) {
            throw new AuthException("You don't have permission to add staff");
        }
        if (role == Role.OWNER && currentUser.role() != Role.OWNER) {
            throw new AuthException("Only the owner can create another owner account");
        }
        return createAccount(username, password, role, fullName);
    }

    /** Used when setting up a new shop, before anyone can sign in. */
    public User createAccount(String username, String password, Role role, String fullName) {
        username = username == null ? "" : username.strip();
        if (!username.matches("[A-Za-z0-9._]{3,20}")) {
            throw new AuthException("Username must be 3–20 letters, numbers, dots or underscores");
        }
        if (password == null || password.length() < MIN_PASSWORD_LENGTH) {
            throw new AuthException("Password must be at least " + MIN_PASSWORD_LENGTH + " characters");
        }
        if (fullName == null || fullName.isBlank()) {
            throw new AuthException("Full name is required");
        }
        if (users.findByUsername(username).isPresent()) {
            throw new AuthException("Username '" + username + "' is already taken");
        }
        String hash = BCrypt.hashpw(password, BCrypt.gensalt());
        return users.save(new User(0, username, hash, role, fullName.strip()));
    }
}
