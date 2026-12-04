package io.github.maksymilianlubieniecki.barbershop.model;

import java.util.regex.Pattern;

/** A customer of the barbershop. Validation happens here, so an invalid client can never exist. */
public record Client(int id, String name, String phone, String email) {

    private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");
    private static final Pattern UK_PHONE = Pattern.compile("^(\\+44|0)\\d{9,10}$");

    public Client {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Client name is required");
        }
        name = name.strip();
        phone = phone == null ? "" : phone.replace(" ", "");
        email = email == null ? "" : email.strip();
        if (!phone.isEmpty() && !UK_PHONE.matcher(phone).matches()) {
            throw new IllegalArgumentException("Phone number must be a UK number, e.g. 07123 456789");
        }
        if (!email.isEmpty() && !EMAIL.matcher(email).matches()) {
            throw new IllegalArgumentException("Email address is not valid");
        }
        if (phone.isEmpty() && email.isEmpty()) {
            throw new IllegalArgumentException("A phone number or an email address is required");
        }
    }

    public Client withId(int newId) {
        return new Client(newId, name, phone, email);
    }
}
