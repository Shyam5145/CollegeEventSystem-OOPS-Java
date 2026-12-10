package db;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import exceptions.AppException;
import models.Club;
import models.ClubStatus;

// CRUD for the clubs table and its club_members table
public class ClubDAO implements Dao<Club, String> {

    @Override
    public void insert(Connection c, Club club) throws SQLException {
        String sql = "INSERT INTO clubs (name, description, coordinator_id, status, id)"
                + " VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            fill(ps, club);
            ps.executeUpdate();
        }
    }

    @Override
    public void update(Connection c, Club club) throws SQLException {
        String sql = "UPDATE clubs SET name = ?, description = ?, coordinator_id = ?, status = ?"
                + " WHERE id = ?";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            fill(ps, club);
            ps.executeUpdate();
        }
    }

    private void fill(PreparedStatement ps, Club club) throws SQLException {
        ps.setString(1, club.getName());
        ps.setString(2, club.getDescription());
        ps.setString(3, club.getCoordinatorId());
        ps.setString(4, club.getStatus().name());
        ps.setString(5, club.getId());
    }

    /** Deleting a club also deletes its members, events and announcements (ON DELETE CASCADE). */
    @Override
    public void delete(Connection c, String id) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("DELETE FROM clubs WHERE id = ?")) {
            ps.setString(1, id);
            ps.executeUpdate();
        }
    }

    /** Reads the clubs, then fills in their members from club_members. */
    @Override
    public List<Club> findAll(Connection c) throws SQLException {
        Map<String, Club> clubs = new LinkedHashMap<>();
        String sql = "SELECT id, name, description, coordinator_id, status FROM clubs ORDER BY rowid";
        try (PreparedStatement ps = c.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Club club = new Club(rs.getString("id"), rs.getString("name"),
                        rs.getString("description"), rs.getString("coordinator_id"),
                        ClubStatus.valueOf(rs.getString("status")));
                clubs.put(club.getId(), club);
            }
        }
        String members = "SELECT club_id, student_id FROM club_members ORDER BY club_id, student_id";
        try (PreparedStatement ps = c.prepareStatement(members); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                try {
                    clubs.get(rs.getString("club_id")).addMember(rs.getString("student_id"));
                } catch (AppException e) {
                    throw new SQLException("Bad row in club_members: " + e.getMessage(), e);
                }
            }
        }
        return new ArrayList<>(clubs.values());
    }

    /** Rewrites the whole club_members table from the clubs in memory. */
    public void saveMembers(Connection c, Iterable<Club> clubs) throws SQLException {
        try (Statement st = c.createStatement()) {
            st.executeUpdate("DELETE FROM club_members");
        }
        String sql = "INSERT INTO club_members (club_id, student_id) VALUES (?, ?)";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            for (Club club : clubs) {
                for (String studentId : club.getSortedMemberIds()) {
                    ps.setString(1, club.getId());
                    ps.setString(2, studentId);
                    ps.addBatch();
                }
            }
            ps.executeBatch();
        }
    }

    @Override
    public Set<String> findKeys(Connection c) throws SQLException {
        Set<String> ids = new HashSet<>();
        try (PreparedStatement ps = c.prepareStatement("SELECT id FROM clubs");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                ids.add(rs.getString(1));
            }
        }
        return ids;
    }

    @Override
    public String keyOf(Club club) {
        return club.getId();
    }
}
