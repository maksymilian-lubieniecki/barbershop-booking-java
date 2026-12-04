package io.github.maksymilianlubieniecki.barbershop.model;

import java.util.EnumSet;
import java.util.Set;

import static io.github.maksymilianlubieniecki.barbershop.model.Permission.*;

/**
 * Staff roles. Instead of checking "is this user the owner?" all over the code,
 * every role lists its permissions here, and the rest of the app only asks
 * {@link #can(Permission)}. Adding a new role means changing this one file.
 */
public enum Role {
    OWNER("Owner", EnumSet.allOf(Permission.class)),
    ADMINISTRATOR("Administrator",
            EnumSet.of(BOOK_APPOINTMENTS, VIEW_ALL_APPOINTMENTS, COMPLETE_APPOINTMENTS, MANAGE_CLIENTS, MANAGE_STAFF)),
    RECEPTIONIST("Receptionist",
            EnumSet.of(BOOK_APPOINTMENTS, VIEW_ALL_APPOINTMENTS, MANAGE_CLIENTS)),
    BARBER("Barber",
            EnumSet.of(VIEW_OWN_SCHEDULE, COMPLETE_APPOINTMENTS));

    private final String displayName;
    private final Set<Permission> permissions;

    Role(String displayName, Set<Permission> permissions) {
        this.displayName = displayName;
        this.permissions = permissions;
    }

    public boolean can(Permission permission) {
        return permissions.contains(permission);
    }

    public String displayName() {
        return displayName;
    }
}
