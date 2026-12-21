package barbershop.model;

import java.util.EnumSet;
import java.util.Set;

import static barbershop.model.Permission.*;

// Each role lists what it can do, so the rest of the code only has to ask can(...)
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
