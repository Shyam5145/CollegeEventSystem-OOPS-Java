package db;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import exceptions.DatabaseException;

/**
 * Read-only SQL reports run straight against the database with JOIN, GROUP BY, HAVING,
 * sub-queries and parameters. Shown in the GUI under Activity Reports -> "SQL queries".
 * Uses the shared connection from DatabaseManager.
 */
public final class ReportQueries {

    /** Each report: a title for the screen and its SQL. "?" marks a parameter. */
    public enum Query {
        CLUB_SUMMARY("Clubs with coordinator, members and events",
            "SELECT c.id AS \"ID\", c.name AS \"Club\", u.name AS \"Coordinator\", c.status AS \"Status\",\n"
          + "       (SELECT COUNT(*) FROM club_members m WHERE m.club_id = c.id) AS \"Members\",\n"
          + "       (SELECT COUNT(*) FROM events e WHERE e.club_id = c.id) AS \"Events\"\n"
          + "FROM clubs c\n"
          + "JOIN users u ON u.id = c.coordinator_id\n"
          + "ORDER BY c.name", false),

        UPCOMING_EVENTS("Upcoming events and free seats",
            "SELECT e.id AS \"ID\", e.name AS \"Event\", COALESCE(c.name, 'College') AS \"Club\",\n"
          + "       e.event_date AS \"Date\", e.venue AS \"Venue\", e.capacity AS \"Capacity\",\n"
          + "       COUNT(r.student_id) AS \"Booked\", e.capacity - COUNT(r.student_id) AS \"Free\"\n"
          + "FROM events e\n"
          + "LEFT JOIN clubs c ON c.id = e.club_id\n"
          + "LEFT JOIN registrations r ON r.event_id = e.id\n"
          + "     AND r.status IN ('REGISTERED', 'ATTENDED', 'ABSENT')\n"
          + "WHERE e.event_date >= ?            -- parameter: today's date\n"
          + "GROUP BY e.id\n"
          + "ORDER BY e.event_date", true),

        STUDENT_PARTICIPATION("Student participation",
            "SELECT u.id AS \"ID\", u.name AS \"Student\", u.year AS \"Year\", u.section AS \"Section\",\n"
          + "       COUNT(r.event_id) AS \"Registrations\",\n"
          + "       SUM(CASE WHEN r.status = 'ATTENDED' THEN 1 ELSE 0 END) AS \"Attended\"\n"
          + "FROM users u\n"
          + "LEFT JOIN registrations r ON r.student_id = u.id\n"
          + "WHERE u.role = 'STUDENT'\n"
          + "GROUP BY u.id\n"
          + "ORDER BY \"Registrations\" DESC, u.id", false),

        TOP_RATED("Rated events (best first)",
            "SELECT e.id AS \"ID\", e.name AS \"Event\", COUNT(t.stars) AS \"Ratings\",\n"
          + "       ROUND(AVG(t.stars), 2) AS \"Average\"\n"
          + "FROM events e\n"
          + "JOIN event_ratings t ON t.event_id = e.id\n"
          + "GROUP BY e.id\n"
          + "HAVING COUNT(t.stars) > 0\n"
          + "ORDER BY \"Average\" DESC", false),

        FEES_BY_CLUB("Fees recorded per club",
            "SELECT COALESCE(c.name, 'College') AS \"Club\", COUNT(r.student_id) AS \"Seats booked\",\n"
          + "       SUM(e.fee) AS \"Fees (Rs)\"\n"
          + "FROM registrations r\n"
          + "JOIN events e ON e.id = r.event_id\n"
          + "LEFT JOIN clubs c ON c.id = e.club_id\n"
          + "WHERE r.status IN ('REGISTERED', 'ATTENDED', 'ABSENT')\n"
          + "GROUP BY e.club_id\n"
          + "ORDER BY \"Fees (Rs)\" DESC", false),

        TABLE_SIZES("Rows in each table",
            "SELECT 'users' AS \"Table\", COUNT(*) AS \"Rows\" FROM users\n"
          + "UNION ALL SELECT 'clubs', COUNT(*) FROM clubs\n"
          + "UNION ALL SELECT 'club_members', COUNT(*) FROM club_members\n"
          + "UNION ALL SELECT 'events', COUNT(*) FROM events\n"
          + "UNION ALL SELECT 'registrations', COUNT(*) FROM registrations\n"
          + "UNION ALL SELECT 'event_waitlist', COUNT(*) FROM event_waitlist\n"
          + "UNION ALL SELECT 'event_ratings', COUNT(*) FROM event_ratings\n"
          + "UNION ALL SELECT 'announcements', COUNT(*) FROM announcements\n"
          + "UNION ALL SELECT 'notices', COUNT(*) FROM notices", false);

        private final String title;
        private final String sql;
        private final boolean needsDate;

        Query(String title, String sql, boolean needsDate) {
            this.title = title;
            this.sql = sql;
            this.needsDate = needsDate;
        }

        public String getSql() {
            return sql;
        }

        @Override
        public String toString() {          // shown in the combo box
            return title;
        }
    }

    /** Column names and rows of one query result. */
    public static final class Result {
        public final String[] columns;
        public final List<Object[]> rows;

        Result(String[] columns, List<Object[]> rows) {
            this.columns = columns;
            this.rows = rows;
        }
    }

    public Result run(Query query) throws DatabaseException {
        try (PreparedStatement ps = DatabaseManager.getConnection().prepareStatement(query.sql)) {
            if (query.needsDate) {
                ps.setString(1, LocalDate.now().toString());
            }
            try (ResultSet rs = ps.executeQuery()) {
                ResultSetMetaData meta = rs.getMetaData();
                String[] columns = new String[meta.getColumnCount()];
                for (int i = 0; i < columns.length; i++) {
                    columns[i] = meta.getColumnLabel(i + 1);
                }
                List<Object[]> rows = new ArrayList<>();
                while (rs.next()) {
                    Object[] row = new Object[columns.length];
                    for (int i = 0; i < columns.length; i++) {
                        row[i] = rs.getObject(i + 1);
                    }
                    rows.add(row);
                }
                return new Result(columns, rows);
            }
        } catch (SQLException e) {
            throw new DatabaseException("Query failed: " + e.getMessage(), e);
        }
    }
}
