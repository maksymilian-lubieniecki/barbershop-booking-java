package barbershop.model;

import java.util.EnumSet;
import java.util.Set;

import static barbershop.model.Permission.*;

// Same access as the Python version. The rest of the code only has to ask can(...)
public enum Role {
    OWNER("Owner",
            EnumSet.complementOf(EnumSet.of(VIEW_OWN_SCHEDULE))),
    ADMINISTRATOR("Administrator",
            EnumSet.complementOf(EnumSet.of(VIEW_OWN_SCHEDULE))),
    RECEPTIONIST("Receptionist",
            EnumSet.of(BOOK_APPOINTMENTS, VIEW_ALL_APPOINTMENTS, MANAGE_CLIENTS, VIEW_STAFF, VIEW_REPORTS)),
    BARBER("Barber",
            EnumSet.of(BOOK_APPOINTMENTS, VIEW_ALL_APPOINTMENTS, VIEW_OWN_SCHEDULE, COMPLETE_APPOINTMENTS,
                    MANAGE_CLIENTS));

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
