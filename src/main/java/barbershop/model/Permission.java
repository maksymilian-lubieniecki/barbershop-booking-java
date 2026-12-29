package barbershop.model;

// Something a signed-in user is allowed to do. Each role has a set of these
public enum Permission {
    BOOK_APPOINTMENTS,
    VIEW_ALL_APPOINTMENTS,
    VIEW_OWN_SCHEDULE,
    COMPLETE_APPOINTMENTS,
    MANAGE_CLIENTS,
    VIEW_STAFF,
    MANAGE_STAFF,
    MANAGE_PAYSLIPS,
    VIEW_REPORTS
}
