package barbershop.model;

import java.util.Objects;

// A member of staff. Barbers are just users with the BARBER role
public final class User {
    private final int id;
    private final String username;
    private final String passwordHash;
    private final Role role;
    private final String fullName;

    public User(int id, String username, String passwordHash, Role role, String fullName) {
        this.id = id;
        this.username = Objects.requireNonNull(username);
        this.passwordHash = Objects.requireNonNull(passwordHash);
        this.role = Objects.requireNonNull(role);
        this.fullName = Objects.requireNonNull(fullName);
    }

    // Returns a copy of this user with the database id filled in
    public User withId(int newId) {
        return new User(newId, username, passwordHash, role, fullName);
    }

    public boolean can(Permission permission) {
        return role.can(permission);
    }

    public boolean isBarber() {
        return role == Role.BARBER;
    }

    public int id() { return id; }
    public String username() { return username; }
    public String passwordHash() { return passwordHash; }
    public Role role() { return role; }
    public String fullName() { return fullName; }

    @Override
    public String toString() {
        return fullName + " (" + role.displayName() + ")";
    }
}
