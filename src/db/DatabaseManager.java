package db;

import java.io.File;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

import exceptions.DatabaseException;

// handles sqlite connection and table setup
public final class DatabaseManager {
    public static final String DB_FILE = "college.db";

    private static String DB_URL = "jdbc:sqlite:data/" + DB_FILE;
    private static Connection connection;

    static {
        try {
            Class.forName("org.sqlite.JDBC");
        } catch (ClassNotFoundException e) {
            throw new RuntimeException("SQLite JDBC driver not found.", e);
        }
    }

    private DatabaseManager() {
    }

    /** Points the database at data/college.db (or FOLDER/college.db) and creates the tables. */
    public static void init(String folder) throws DatabaseException {
        closeConnection();
        DB_URL = "jdbc:sqlite:" + new File(folder, DB_FILE).getPath();
        createTables();
    }

    // get shared connection (reopen if closed)
    public static Connection getConnection() throws SQLException {
        if (connection == null || connection.isClosed()) {
            connection = DriverManager.getConnection(DB_URL);
            try (Statement st = connection.createStatement()) {
                st.execute("PRAGMA foreign_keys = ON");     // SQLite has them off by default
            }
        }
        return connection;
    }

    public static void closeConnection() {
        try {
            if (connection != null && !connection.isClosed()) {
                connection.close();
            }
        } catch (SQLException e) {
            System.err.println("Warning: could not close the database: " + e.getMessage());
        }
    }

    // create tables if they don't exist (same SQL as sql/schema.sql)
    private static void createTables() throws DatabaseException {
        String[] tables = {
            "CREATE TABLE IF NOT EXISTS users ("
                + " id            TEXT PRIMARY KEY,"
                + " role          TEXT NOT NULL CHECK (role IN ('ADMIN','COORDINATOR','STUDENT')),"
                + " name          TEXT NOT NULL,"
                + " email         TEXT NOT NULL,"
                + " password_hash TEXT NOT NULL,"
                + " year          INTEGER CHECK (year BETWEEN 1 AND 4),"   // students only
                + " section       TEXT)",

            "CREATE TABLE IF NOT EXISTS clubs ("
                + " id             TEXT PRIMARY KEY,"
                + " name           TEXT NOT NULL,"
                + " description    TEXT NOT NULL,"
                + " coordinator_id TEXT NOT NULL REFERENCES users(id),"
                + " status         TEXT NOT NULL CHECK (status IN ('PENDING','APPROVED','REJECTED')))",

            "CREATE TABLE IF NOT EXISTS club_members ("
                + " club_id    TEXT NOT NULL REFERENCES clubs(id) ON DELETE CASCADE,"
                + " student_id TEXT NOT NULL REFERENCES users(id),"
                + " PRIMARY KEY (club_id, student_id))",

            // club_id NULL means a college-wide event
            "CREATE TABLE IF NOT EXISTS events ("
                + " id         TEXT PRIMARY KEY,"
                + " name       TEXT NOT NULL,"
                + " club_id    TEXT REFERENCES clubs(id) ON DELETE CASCADE,"
                + " category   TEXT NOT NULL,"
                + " event_date TEXT NOT NULL,"
                + " venue      TEXT NOT NULL,"
                + " capacity   INTEGER NOT NULL CHECK (capacity > 0),"
                + " fee        REAL NOT NULL DEFAULT 0 CHECK (fee >= 0))",

            "CREATE TABLE IF NOT EXISTS registrations ("
                + " student_id TEXT NOT NULL REFERENCES users(id),"
                + " event_id   TEXT NOT NULL REFERENCES events(id) ON DELETE CASCADE,"
                + " status     TEXT NOT NULL,"
                + " PRIMARY KEY (student_id, event_id))",

            "CREATE TABLE IF NOT EXISTS event_waitlist ("
                + " event_id   TEXT NOT NULL REFERENCES events(id) ON DELETE CASCADE,"
                + " position   INTEGER NOT NULL,"
                + " student_id TEXT NOT NULL REFERENCES users(id),"
                + " PRIMARY KEY (event_id, student_id))",

            "CREATE TABLE IF NOT EXISTS event_ratings ("
                + " event_id   TEXT NOT NULL REFERENCES events(id) ON DELETE CASCADE,"
                + " student_id TEXT NOT NULL REFERENCES users(id),"
                + " stars      INTEGER NOT NULL CHECK (stars BETWEEN 1 AND 5),"
                + " PRIMARY KEY (event_id, student_id))",

            // club_id NULL means a college-wide announcement
            "CREATE TABLE IF NOT EXISTS announcements ("
                + " id        INTEGER PRIMARY KEY AUTOINCREMENT,"
                + " club_id   TEXT REFERENCES clubs(id) ON DELETE CASCADE,"
                + " posted_on TEXT NOT NULL,"
                + " message   TEXT NOT NULL)",

            "CREATE TABLE IF NOT EXISTS notices ("
                + " id       INTEGER PRIMARY KEY AUTOINCREMENT,"
                + " user_id  TEXT NOT NULL REFERENCES users(id),"
                + " position INTEGER NOT NULL,"     // 0 = newest, as in User.getInbox()
                + " message  TEXT NOT NULL)",
        };
        try (Statement st = getConnection().createStatement()) {
            for (String sql : tables) {
                st.executeUpdate(sql);
            }
        } catch (SQLException e) {
            throw new DatabaseException("Could not create the database tables: " + e.getMessage(), e);
        }
    }
}
