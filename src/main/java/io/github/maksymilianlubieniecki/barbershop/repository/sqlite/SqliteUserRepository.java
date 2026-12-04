package io.github.maksymilianlubieniecki.barbershop.repository.sqlite;

import io.github.maksymilianlubieniecki.barbershop.model.Role;
import io.github.maksymilianlubieniecki.barbershop.model.User;
import io.github.maksymilianlubieniecki.barbershop.repository.UserRepository;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class SqliteUserRepository implements UserRepository {

    private final Database db;

    public SqliteUserRepository(Database db) {
        this.db = db;
    }

    @Override
    public User save(User user) {
        if (user.id() == 0) {
            String sql = "INSERT INTO users (username, password_hash, role, full_name) VALUES (?, ?, ?, ?)";
            try (PreparedStatement ps = db.connection().prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                bind(ps, user);
                ps.executeUpdate();
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    keys.next();
                    return user.withId(keys.getInt(1));
                }
            } catch (SQLException e) {
                throw new DataAccessException("Could not add user " + user.username(), e);
            }
        }
        String sql = "UPDATE users SET username = ?, password_hash = ?, role = ?, full_name = ? WHERE id = ?";
        try (PreparedStatement ps = db.connection().prepareStatement(sql)) {
            bind(ps, user);
            ps.setInt(5, user.id());
            ps.executeUpdate();
            return user;
        } catch (SQLException e) {
            throw new DataAccessException("Could not update user " + user.id(), e);
        }
    }

    private static void bind(PreparedStatement ps, User user) throws SQLException {
        ps.setString(1, user.username());
        ps.setString(2, user.passwordHash());
        ps.setString(3, user.role().name());
        ps.setString(4, user.fullName());
    }

    @Override
    public Optional<User> findById(int id) {
        return queryOne("SELECT * FROM users WHERE id = ?", id);
    }

    @Override
    public Optional<User> findByUsername(String username) {
        return queryOne("SELECT * FROM users WHERE username = ?", username);
    }

    @Override
    public List<User> findAll() {
        return query("SELECT * FROM users ORDER BY full_name");
    }

    @Override
    public List<User> findBarbers() {
        return query("SELECT * FROM users WHERE role = ? ORDER BY full_name", Role.BARBER.name());
    }

    private Optional<User> queryOne(String sql, Object param) {
        return query(sql, param).stream().findFirst();
    }

    private List<User> query(String sql, Object... params) {
        try (PreparedStatement ps = db.connection().prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) {
                ps.setObject(i + 1, params[i]);
            }
            try (ResultSet rs = ps.executeQuery()) {
                List<User> users = new ArrayList<>();
                while (rs.next()) {
                    users.add(new User(rs.getInt("id"), rs.getString("username"), rs.getString("password_hash"),
                            Role.valueOf(rs.getString("role")), rs.getString("full_name")));
                }
                return users;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not read users", e);
        }
    }
}
