package io.github.maksymilianlubieniecki.barbershop.model;

/** Something a signed-in user is allowed to do. Each {@link Role} holds a set of these. */
public enum Permission {
    BOOK_APPOINTMENTS,
    VIEW_ALL_APPOINTMENTS,
    VIEW_OWN_SCHEDULE,
    COMPLETE_APPOINTMENTS,
    MANAGE_CLIENTS,
    MANAGE_STAFF,
    VIEW_REPORTS
}
