package io.github.maksymilianlubieniecki.barbershop.service;

/** Thrown when signing in or registering fails. The message is shown to the user. */
public class AuthException extends RuntimeException {
    public AuthException(String message) {
        super(message);
    }
}
