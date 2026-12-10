package db;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

import models.User;
import utilities.Pair;

// the notices table: each user's inbox messages
public class NoticeDAO {

    public void deleteAll(Connection c) throws SQLException {
        try (Statement st = c.createStatement()) {
            st.executeUpdate("DELETE FROM notices");
        }
    }

    /** Rewrites the table from every user's inbox (position 0 = newest message). */
    public void replaceAll(Connection c, Iterable<User> users) throws SQLException {
        deleteAll(c);
        String sql = "INSERT INTO notices (user_id, position, message) VALUES (?, ?, ?)";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            for (User u : users) {
                List<String> inbox = u.getInbox();
                for (int i = 0; i < inbox.size(); i++) {
                    ps.setString(1, u.getId());
                    ps.setInt(2, i);
                    ps.setString(3, inbox.get(i));
                    ps.addBatch();
                }
            }
            ps.executeBatch();
        }
    }

    /** (user ID, message) pairs, oldest first, because User.receive() adds at the front. */
    public List<Pair<String, String>> findAllOldestFirst(Connection c) throws SQLException {
        List<Pair<String, String>> list = new ArrayList<>();
        String sql = "SELECT user_id, message FROM notices ORDER BY user_id, position DESC";
        try (PreparedStatement ps = c.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(new Pair<>(rs.getString("user_id"), rs.getString("message")));
            }
        }
        return list;
    }
}
