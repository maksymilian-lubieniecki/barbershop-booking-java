package barbershop.service;

import barbershop.model.Permission;
import barbershop.model.Role;
import barbershop.model.User;
import barbershop.repository.UserRepository;
import org.mindrot.jbcrypt.BCrypt;

// Signing in and adding staff accounts. Passwords are hashed with bcrypt and never stored as plain text
public class AuthService {

    public static final int MIN_PASSWORD_LENGTH = 8;

    private final UserRepository users;

    public AuthService(UserRepository users) {
        this.users = users;
    }

    // Same error for a wrong username or password, so you can't guess which usernames exist
    public User login(String username, String password) {
        return users.findByUsername(username.strip())
                .filter(u -> BCrypt.checkpw(password, u.passwordHash()))
                .orElseThrow(() -> new AuthException("Incorrect username or password"));
    }

    // Adds a new member of staff. Only users with MANAGE_STAFF may do this
    public User register(User currentUser, String username, String password, Role role, String fullName) {
        if (currentUser == null || !currentUser.can(Permission.MANAGE_STAFF)) {
            throw new AuthException("You don't have permission to add staff");
        }
        if (role == Role.OWNER && users.findAll().stream().anyMatch(u -> u.role() == Role.OWNER)) {
            throw new AuthException("There is already an owner");
        }
        return createAccount(username, password, role, fullName);
    }

    public void resetPassword(User currentUser, int userId, String newPassword) {
        if (currentUser == null || !currentUser.can(Permission.MANAGE_STAFF)) {
            throw new AuthException("You don't have permission to reset passwords");
        }
        User user = users.findById(userId)
                .orElseThrow(() -> new AuthException("No user with id " + userId));
        if (user.role() == Role.OWNER && currentUser.role() != Role.OWNER) {
            throw new AuthException("Only the owner can reset the owner's password");
        }
        checkPassword(newPassword);
        users.save(new User(user.id(), user.username(), hash(newPassword), user.role(), user.fullName()));
    }

    // Used when setting up a new shop, before anyone can sign in
    public User createAccount(String username, String password, Role role, String fullName) {
        username = username == null ? "" : username.strip();
        if (!username.matches("[A-Za-z0-9._]{3,20}")) {
            throw new AuthException("Username must be 3–20 letters, numbers, dots or underscores");
        }
        checkPassword(password);
        if (fullName == null || fullName.isBlank()) {
            throw new AuthException("Full name is required");
        }
        if (users.findByUsername(username).isPresent()) {
            throw new AuthException("Username '" + username + "' is already taken");
        }
        return users.save(new User(0, username, hash(password), role, fullName.strip()));
    }

    private static void checkPassword(String password) {
        if (password == null || password.length() < MIN_PASSWORD_LENGTH) {
            throw new AuthException("Password must be at least " + MIN_PASSWORD_LENGTH + " characters");
        }
    }

    private static String hash(String password) {
        return BCrypt.hashpw(password, BCrypt.gensalt());
    }
}
