package db;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import exceptions.AppException;
import models.Announcement;
import models.Event;
import models.EventCategory;

// CRUD for the events table and its event_waitlist and event_ratings tables
public class EventDAO implements Dao<Event, String> {

    @Override
    public void insert(Connection c, Event e) throws SQLException {
        String sql = "INSERT INTO events (name, club_id, category, event_date, venue, capacity,"
                + " fee, id) VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            fill(ps, e);
            ps.executeUpdate();
        }
    }

    @Override
    public void update(Connection c, Event e) throws SQLException {
        String sql = "UPDATE events SET name = ?, club_id = ?, category = ?, event_date = ?,"
                + " venue = ?, capacity = ?, fee = ? WHERE id = ?";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            fill(ps, e);
            ps.executeUpdate();
        }
    }

    private void fill(PreparedStatement ps, Event e) throws SQLException {
        ps.setString(1, e.getName());
        ps.setString(2, toDbClub(e.getClubId()));
        ps.setString(3, e.getCategory().name());
        ps.setString(4, e.getDate().toString());          // yyyy-mm-dd
        ps.setString(5, e.getVenue());
        ps.setInt(6, e.getCapacity());
        ps.setDouble(7, e.getFee());
        ps.setString(8, e.getId());
    }

    /** Deleting an event also deletes its registrations, waitlist and ratings (CASCADE). */
    @Override
    public void delete(Connection c, String id) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("DELETE FROM events WHERE id = ?")) {
            ps.setString(1, id);
            ps.executeUpdate();
        }
    }

    /** Reads the events, then their waiting lists and ratings. */
    @Override
    public List<Event> findAll(Connection c) throws SQLException {
        Map<String, Event> events = new LinkedHashMap<>();
        String sql = "SELECT id, name, club_id, category, event_date, venue, capacity, fee"
                + " FROM events ORDER BY rowid";
        try (PreparedStatement ps = c.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Event e = new Event(rs.getString("id"), rs.getString("name"),
                        fromDbClub(rs.getString("club_id")),
                        EventCategory.valueOf(rs.getString("category")),
                        LocalDate.parse(rs.getString("event_date")), rs.getString("venue"),
                        rs.getInt("capacity"), rs.getDouble("fee"));
                events.put(e.getId(), e);
            }
        }
        String waitlist = "SELECT event_id, student_id FROM event_waitlist ORDER BY event_id, position";
        try (PreparedStatement ps = c.prepareStatement(waitlist); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                try {
                    events.get(rs.getString("event_id")).joinWaitlist(rs.getString("student_id"));
                } catch (AppException e) {
                    throw new SQLException("Bad row in event_waitlist: " + e.getMessage(), e);
                }
            }
        }
        String ratings = "SELECT event_id, student_id, stars FROM event_ratings ORDER BY rowid";
        try (PreparedStatement ps = c.prepareStatement(ratings); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                try {
                    events.get(rs.getString("event_id"))
                            .addRating(rs.getString("student_id"), rs.getInt("stars"));
                } catch (AppException e) {
                    throw new SQLException("Bad row in event_ratings: " + e.getMessage(), e);
                }
            }
        }
        return new ArrayList<>(events.values());
    }

    /** Rewrites event_waitlist and event_ratings from the events in memory. */
    public void saveWaitlistsAndRatings(Connection c, Iterable<Event> events) throws SQLException {
        try (Statement st = c.createStatement()) {
            st.executeUpdate("DELETE FROM event_waitlist");
            st.executeUpdate("DELETE FROM event_ratings");
        }
        try (PreparedStatement wait = c.prepareStatement(
                "INSERT INTO event_waitlist (event_id, position, student_id) VALUES (?, ?, ?)");
             PreparedStatement rate = c.prepareStatement(
                "INSERT INTO event_ratings (event_id, student_id, stars) VALUES (?, ?, ?)")) {
            for (Event e : events) {
                int position = 1;
                for (String studentId : e.getWaitlistIds()) {
                    wait.setString(1, e.getId());
                    wait.setInt(2, position++);
                    wait.setString(3, studentId);
                    wait.addBatch();
                }
                for (String entry : e.getRatingEntries()) {         // "S001:4"
                    int colon = entry.indexOf(':');
                    rate.setString(1, e.getId());
                    rate.setString(2, entry.substring(0, colon));
                    rate.setInt(3, Integer.parseInt(entry.substring(colon + 1)));
                    rate.addBatch();
                }
            }
            wait.executeBatch();
            rate.executeBatch();
        }
    }

    @Override
    public Set<String> findKeys(Connection c) throws SQLException {
        Set<String> ids = new HashSet<>();
        try (PreparedStatement ps = c.prepareStatement("SELECT id FROM events");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                ids.add(rs.getString(1));
            }
        }
        return ids;
    }

    @Override
    public String keyOf(Event e) {
        return e.getId();
    }

    /** College-wide items have no club: stored as NULL so the foreign key stays valid. */
    static String toDbClub(String clubId) {
        return Announcement.COLLEGE.equals(clubId) ? null : clubId;
    }

    static String fromDbClub(String clubId) {
        return clubId == null ? Announcement.COLLEGE : clubId;
    }
}
