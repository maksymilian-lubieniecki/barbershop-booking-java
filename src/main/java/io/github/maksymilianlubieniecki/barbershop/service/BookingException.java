package io.github.maksymilianlubieniecki.barbershop.service;

/** Thrown when a booking breaks a rule, e.g. the barber is already busy. The message is shown to the user. */
public class BookingException extends RuntimeException {
    public BookingException(String message) {
        super(message);
    }
}
