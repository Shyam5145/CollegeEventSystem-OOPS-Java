package db;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import models.Registration;
import models.RegistrationStatus;
import utilities.Pair;

// CRUD for the registrations table. Its key is (student_id, event_id), held in a Pair.
public class RegistrationDAO implements Dao<Registration, Pair<String, String>> {

    @Override
    public void insert(Connection c, Registration r) throws SQLException {
        String sql = "INSERT INTO registrations (status, student_id, event_id) VALUES (?, ?, ?)";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            fill(ps, r);
            ps.executeUpdate();
        }
    }

    @Override
    public void update(Connection c, Registration r) throws SQLException {
        String sql = "UPDATE registrations SET status = ? WHERE student_id = ? AND event_id = ?";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            fill(ps, r);
            ps.executeUpdate();
        }
    }

    private void fill(PreparedStatement ps, Registration r) throws SQLException {
        ps.setString(1, r.getStatus().name());
        ps.setString(2, r.getStudentId());
        ps.setString(3, r.getEventId());
    }

    @Override
    public void delete(Connection c, Pair<String, String> key) throws SQLException {
        String sql = "DELETE FROM registrations WHERE student_id = ? AND event_id = ?";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, key.getFirst());
            ps.setString(2, key.getSecond());
            ps.executeUpdate();
        }
    }

    @Override
    public List<Registration> findAll(Connection c) throws SQLException {
        List<Registration> list = new ArrayList<>();
        String sql = "SELECT student_id, event_id, status FROM registrations ORDER BY rowid";
        try (PreparedStatement ps = c.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(new Registration(rs.getString("student_id"), rs.getString("event_id"),
                        RegistrationStatus.valueOf(rs.getString("status"))));
            }
        }
        return list;
    }

    @Override
    public Set<Pair<String, String>> findKeys(Connection c) throws SQLException {
        Set<Pair<String, String>> keys = new HashSet<>();
        try (PreparedStatement ps = c.prepareStatement("SELECT student_id, event_id FROM registrations");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                keys.add(new Pair<>(rs.getString(1), rs.getString(2)));
            }
        }
        return keys;
    }

    @Override
    public Pair<String, String> keyOf(Registration r) {
        return new Pair<>(r.getStudentId(), r.getEventId());
    }
}
