package barbershop.ui;

import barbershop.model.Money;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.PrintStream;
import java.io.UncheckedIOException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;

// Reads and validates typed input, asking again until it gets something usable
public class Input {

    // Thrown when the input stream ends (e.g. Ctrl+D), so the app can exit cleanly
    public static class EndOfInput extends RuntimeException { }

    private final BufferedReader in;
    private final PrintStream out;

    public Input(BufferedReader in, PrintStream out) {
        this.in = in;
        this.out = out;
    }

    public String text(String prompt) {
        out.print(prompt + ": ");
        out.flush();
        try {
            String line = in.readLine();
            if (line == null) {
                throw new EndOfInput();
            }
            return line.strip();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public String required(String prompt) {
        while (true) {
            String value = text(prompt);
            if (!value.isEmpty()) {
                return value;
            }
            out.println("  Please enter a value.");
        }
    }

    public int number(String prompt, int min, int max) {
        while (true) {
            String value = text(prompt);
            try {
                int n = Integer.parseInt(value);
                if (n >= min && n <= max) {
                    return n;
                }
            } catch (NumberFormatException ignored) {
                // fall through to the message below
            }
            out.printf("  Enter a number from %d to %d.%n", min, max);
        }
    }

    // An amount in pounds, returned in pence
    public int money(String prompt) {
        while (true) {
            try {
                return Money.parse(text(prompt));
            } catch (ArithmeticException | NumberFormatException e) {
                out.println("  Enter an amount like 12.50.");
            }
        }
    }

    // Shows the current value and keeps it if nothing is typed
    public String edit(String prompt, String current) {
        String value = text(prompt + " [" + current + "]");
        return value.isEmpty() ? current : value;
    }

    // Accepts "2026-12-07", or "today" / "tomorrow"
    public LocalDate date(String prompt, LocalDate today) {
        while (true) {
            String value = text(prompt + " (YYYY-MM-DD, today, tomorrow)").toLowerCase();
            switch (value) {
                case "today" -> { return today; }
                case "tomorrow" -> { return today.plusDays(1); }
                default -> {
                    try {
                        return LocalDate.parse(value);
                    } catch (DateTimeParseException e) {
                        out.println("  That isn't a valid date.");
                    }
                }
            }
        }
    }

    public LocalTime time(String prompt) {
        while (true) {
            String value = text(prompt + " (HH:MM)");
            try {
                return LocalTime.parse(value.length() == 4 ? "0" + value : value);
            } catch (DateTimeParseException e) {
                out.println("  That isn't a valid time, e.g. 14:30.");
            }
        }
    }

    public boolean yes(String prompt) {
        return text(prompt + " (y/n)").toLowerCase().startsWith("y");
    }
}
