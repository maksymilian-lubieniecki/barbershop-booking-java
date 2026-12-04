package io.github.maksymilianlubieniecki.barbershop.repository.sqlite;

import io.github.maksymilianlubieniecki.barbershop.model.Treatment;
import io.github.maksymilianlubieniecki.barbershop.repository.TreatmentRepository;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class SqliteTreatmentRepository implements TreatmentRepository {

    private final Database db;

    public SqliteTreatmentRepository(Database db) {
        this.db = db;
    }

    @Override
    public Treatment save(Treatment t) {
        boolean isNew = t.id() == 0;
        String sql = isNew
                ? "INSERT INTO treatments (name, duration_minutes, price_pence) VALUES (?, ?, ?)"
                : "UPDATE treatments SET name = ?, duration_minutes = ?, price_pence = ? WHERE id = ?";
        try (PreparedStatement ps = db.connection().prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, t.name());
            ps.setInt(2, t.durationMinutes());
            ps.setInt(3, t.pricePence());
            if (!isNew) {
                ps.setInt(4, t.id());
            }
            ps.executeUpdate();
            if (!isNew) {
                return t;
            }
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                return new Treatment(keys.getInt(1), t.name(), t.durationMinutes(), t.pricePence());
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not save treatment " + t.name(), e);
        }
    }

    @Override
    public Optional<Treatment> findById(int id) {
        return query("SELECT * FROM treatments WHERE id = ?", id).stream().findFirst();
    }

    @Override
    public List<Treatment> findAll() {
        return query("SELECT * FROM treatments ORDER BY price_pence");
    }

    private List<Treatment> query(String sql, Object... params) {
        try (PreparedStatement ps = db.connection().prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) {
                ps.setObject(i + 1, params[i]);
            }
            try (ResultSet rs = ps.executeQuery()) {
                List<Treatment> list = new ArrayList<>();
                while (rs.next()) {
                    list.add(new Treatment(rs.getInt("id"), rs.getString("name"),
                            rs.getInt("duration_minutes"), rs.getInt("price_pence")));
                }
                return list;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not read treatments", e);
        }
    }
}
