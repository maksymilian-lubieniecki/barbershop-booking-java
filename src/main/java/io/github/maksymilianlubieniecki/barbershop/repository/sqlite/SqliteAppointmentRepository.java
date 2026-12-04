package io.github.maksymilianlubieniecki.barbershop.repository.sqlite;

import io.github.maksymilianlubieniecki.barbershop.model.Appointment;
import io.github.maksymilianlubieniecki.barbershop.model.AppointmentStatus;
import io.github.maksymilianlubieniecki.barbershop.repository.AppointmentRepository;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Start times are stored as ISO text such as "2026-12-04T14:30".
 * That format sorts correctly as plain text, so ORDER BY and date ranges just work.
 */
public class SqliteAppointmentRepository implements AppointmentRepository {

    private final Database db;

    public SqliteAppointmentRepository(Database db) {
        this.db = db;
    }

    @Override
    public Appointment save(Appointment a) {
        boolean isNew = a.id() == 0;
        String sql = isNew
                ? """
                  INSERT INTO appointments
                    (client_id, barber_id, treatment_id, start, duration_minutes, price_pence, status)
                  VALUES (?, ?, ?, ?, ?, ?, ?)"""
                : """
                  UPDATE appointments SET client_id = ?, barber_id = ?, treatment_id = ?, start = ?,
                    duration_minutes = ?, price_pence = ?, status = ?
                  WHERE id = ?""";
        try (PreparedStatement ps = db.connection().prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, a.clientId());
            ps.setInt(2, a.barberId());
            ps.setInt(3, a.treatmentId());
            ps.setString(4, a.start().toString());
            ps.setInt(5, a.durationMinutes());
            ps.setInt(6, a.pricePence());
            ps.setString(7, a.status().name());
            if (!isNew) {
                ps.setInt(8, a.id());
            }
            ps.executeUpdate();
            if (!isNew) {
                return a;
            }
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                return a.withId(keys.getInt(1));
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not save appointment", e);
        }
    }

    @Override
    public Optional<Appointment> findById(int id) {
        return query("SELECT * FROM appointments WHERE id = ?", id).stream().findFirst();
    }

    @Override
    public List<Appointment> findAll() {
        return query("SELECT * FROM appointments ORDER BY start");
    }

    @Override
    public List<Appointment> findByDate(LocalDate date) {
        return query("SELECT * FROM appointments WHERE start >= ? AND start < ? ORDER BY start",
                date.atStartOfDay().toString(), date.plusDays(1).atStartOfDay().toString());
    }

    @Override
    public List<Appointment> findByBarberAndDate(int barberId, LocalDate date) {
        return query("SELECT * FROM appointments WHERE barber_id = ? AND start >= ? AND start < ? ORDER BY start",
                barberId, date.atStartOfDay().toString(), date.plusDays(1).atStartOfDay().toString());
    }

    @Override
    public List<Appointment> findByClient(int clientId) {
        return query("SELECT * FROM appointments WHERE client_id = ? ORDER BY start", clientId);
    }

    private List<Appointment> query(String sql, Object... params) {
        try (PreparedStatement ps = db.connection().prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) {
                ps.setObject(i + 1, params[i]);
            }
            try (ResultSet rs = ps.executeQuery()) {
                List<Appointment> list = new ArrayList<>();
                while (rs.next()) {
                    list.add(new Appointment(
                            rs.getInt("id"),
                            rs.getInt("client_id"),
                            rs.getInt("barber_id"),
                            rs.getInt("treatment_id"),
                            LocalDateTime.parse(rs.getString("start")),
                            rs.getInt("duration_minutes"),
                            rs.getInt("price_pence"),
                            AppointmentStatus.valueOf(rs.getString("status"))));
                }
                return list;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not read appointments", e);
        }
    }
}
