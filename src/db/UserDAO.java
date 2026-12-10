package db;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import models.Administrator;
import models.ClubCoordinator;
import models.Role;
import models.Student;
import models.User;

// CRUD for the users table
public class UserDAO implements Dao<User, String> {

    @Override
    public void insert(Connection c, User u) throws SQLException {
        String sql = "INSERT INTO users (role, name, email, password_hash, year, section, id)"
                + " VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            fill(ps, u);
            ps.executeUpdate();
        }
    }

    @Override
    public void update(Connection c, User u) throws SQLException {
        String sql = "UPDATE users SET role = ?, name = ?, email = ?, password_hash = ?,"
                + " year = ?, section = ? WHERE id = ?";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            fill(ps, u);
            ps.executeUpdate();
        }
    }

    /** Same parameter order for INSERT and UPDATE; the id is always last. */
    private void fill(PreparedStatement ps, User u) throws SQLException {
        ps.setString(1, u.getRole().name());
        ps.setString(2, u.getName());
        ps.setString(3, u.getEmail());
        ps.setString(4, u.getPasswordHash());
        if (u instanceof Student) {
            Student s = (Student) u;
            ps.setInt(5, s.getYear());
            ps.setString(6, String.valueOf(s.getSection()));
        } else {
            ps.setNull(5, Types.INTEGER);
            ps.setNull(6, Types.VARCHAR);
        }
        ps.setString(7, u.getId());
    }

    @Override
    public void delete(Connection c, String id) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("DELETE FROM users WHERE id = ?")) {
            ps.setString(1, id);
            ps.executeUpdate();
        }
    }

    @Override
    public List<User> findAll(Connection c) throws SQLException {
        List<User> users = new ArrayList<>();
        String sql = "SELECT id, role, name, email, password_hash, year, section"
                + " FROM users ORDER BY rowid";
        try (PreparedStatement ps = c.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                String id = rs.getString("id");
                String name = rs.getString("name");
                String email = rs.getString("email");
                String hash = rs.getString("password_hash");
                switch (Role.valueOf(rs.getString("role"))) {
                    case ADMIN:
                        users.add(new Administrator(id, name, email, hash));
                        break;
                    case COORDINATOR:
                        users.add(new ClubCoordinator(id, name, email, hash));
                        break;
                    default:
                        users.add(new Student(id, name, email, hash, rs.getInt("year"),
                                rs.getString("section").charAt(0)));
                }
            }
        }
        return users;
    }

    public int count(Connection c) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("SELECT COUNT(*) FROM users");
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    @Override
    public Set<String> findKeys(Connection c) throws SQLException {
        Set<String> ids = new HashSet<>();
        try (PreparedStatement ps = c.prepareStatement("SELECT id FROM users");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                ids.add(rs.getString(1));
            }
        }
        return ids;
    }

    @Override
    public String keyOf(User u) {
        return u.getId();
    }
}
