package barbershop.model;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Map;
import java.util.Optional;

// When the shop is open. Days missing from the map are closed
public final class OpeningHours {

    public record Hours(LocalTime opens, LocalTime closes) { }

    private final Map<DayOfWeek, Hours> week;

    public OpeningHours(Map<DayOfWeek, Hours> week) {
        this.week = Map.copyOf(week);
    }

    public Optional<Hours> on(LocalDate date) {
        return Optional.ofNullable(week.get(date.getDayOfWeek()));
    }

    // True if the whole period from start to end falls inside one day's opening hours
    public boolean covers(LocalDateTime start, LocalDateTime end) {
        if (!start.toLocalDate().equals(end.toLocalDate())) {
            return false;
        }
        return on(start.toLocalDate())
                .map(h -> !start.toLocalTime().isBefore(h.opens()) && !end.toLocalTime().isAfter(h.closes()))
                .orElse(false);
    }
}
