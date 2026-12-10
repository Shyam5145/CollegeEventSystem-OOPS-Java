package db;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import models.Announcement;

// insert / read / delete for the announcements table
public class AnnouncementDAO {

    public void insert(Connection c, Announcement a) throws SQLException {
        String sql = "INSERT INTO announcements (club_id, posted_on, message) VALUES (?, ?, ?)";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, EventDAO.toDbClub(a.getClubId()));
            ps.setString(2, a.getDate().toString());
            ps.setString(3, a.getMessage());
            ps.executeUpdate();
        }
    }

    public List<Announcement> findAll(Connection c) throws SQLException {
        List<Announcement> list = new ArrayList<>();
        String sql = "SELECT club_id, posted_on, message FROM announcements ORDER BY id";
        try (PreparedStatement ps = c.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(new Announcement(EventDAO.fromDbClub(rs.getString("club_id")),
                        LocalDate.parse(rs.getString("posted_on")), rs.getString("message")));
            }
        }
        return list;
    }

    /** Announcements have no ID in the Java model, so the table is rewritten on each save. */
    public void replaceAll(Connection c, List<Announcement> announcements) throws SQLException {
        try (Statement st = c.createStatement()) {
            st.executeUpdate("DELETE FROM announcements");
        }
        for (Announcement a : announcements) {
            insert(c, a);
        }
    }
}
