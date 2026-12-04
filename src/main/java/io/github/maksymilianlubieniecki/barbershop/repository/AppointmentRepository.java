package io.github.maksymilianlubieniecki.barbershop.repository;

import io.github.maksymilianlubieniecki.barbershop.model.Appointment;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface AppointmentRepository {
    /** Inserts a new appointment (id 0) or updates an existing one. */
    Appointment save(Appointment appointment);
    Optional<Appointment> findById(int id);
    List<Appointment> findAll();
    /** All appointments starting on the given day, sorted by start time. */
    List<Appointment> findByDate(LocalDate date);
    List<Appointment> findByBarberAndDate(int barberId, LocalDate date);
    List<Appointment> findByClient(int clientId);
}
