package barbershop.repository.sqlite;

import barbershop.model.Client;
import barbershop.repository.ClientRepository;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class SqliteClientRepository implements ClientRepository {

    private final Database db;

    public SqliteClientRepository(Database db) {
        this.db = db;
    }

    @Override
    public Client save(Client client) {
        boolean isNew = client.id() == 0;
        String sql = isNew
                ? "INSERT INTO clients (name, phone, email) VALUES (?, ?, ?)"
                : "UPDATE clients SET name = ?, phone = ?, email = ? WHERE id = ?";
        try (PreparedStatement ps = db.connection().prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, client.name());
            ps.setString(2, client.phone());
            ps.setString(3, client.email());
            if (!isNew) {
                ps.setInt(4, client.id());
            }
            ps.executeUpdate();
            if (!isNew) {
                return client;
            }
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                return client.withId(keys.getInt(1));
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not save client " + client.name(), e);
        }
    }

    @Override
    public Optional<Client> findById(int id) {
        return query("SELECT * FROM clients WHERE id = ?", id).stream().findFirst();
    }

    @Override
    public Optional<Client> findByEmail(String email) {
        return query("SELECT * FROM clients WHERE email = ? COLLATE NOCASE", email.strip()).stream().findFirst();
    }

    @Override
    public List<Client> findAll() {
        return query("SELECT * FROM clients ORDER BY name COLLATE NOCASE");
    }

    @Override
    public List<Client> search(String text) {
        String like = "%" + text.strip() + "%";
        return query("""
                SELECT * FROM clients
                WHERE name LIKE ? OR phone LIKE ? OR email LIKE ?
                ORDER BY name COLLATE NOCASE""", like, like, like);
    }

    @Override
    public void delete(int id) {
        try (PreparedStatement ps = db.connection().prepareStatement("DELETE FROM clients WHERE id = ?")) {
            ps.setInt(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            // Most likely the client still has appointments (foreign key)
            throw new DataAccessException("Could not delete client " + id + " (do they still have appointments?)", e);
        }
    }

    private List<Client> query(String sql, Object... params) {
        try (PreparedStatement ps = db.connection().prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) {
                ps.setObject(i + 1, params[i]);
            }
            try (ResultSet rs = ps.executeQuery()) {
                List<Client> clients = new ArrayList<>();
                while (rs.next()) {
                    clients.add(new Client(rs.getInt("id"), rs.getString("name"),
                            rs.getString("phone"), rs.getString("email")));
                }
                return clients;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not read clients", e);
        }
    }
}
