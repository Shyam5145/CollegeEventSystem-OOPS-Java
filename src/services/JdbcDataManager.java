package services;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.Collection;
import java.util.HashSet;
import java.util.Set;

import db.AnnouncementDAO;
import db.ClubDAO;
import db.Dao;
import db.DatabaseManager;
import db.EventDAO;
import db.NoticeDAO;
import db.RegistrationDAO;
import db.UserDAO;
import exceptions.AppException;
import exceptions.DataFileException;
import exceptions.DatabaseException;
import models.Club;
import models.Event;
import models.Registration;
import models.User;
import utilities.FileStore;
import utilities.Pair;

/**
 * Saves and loads all data in the SQLite database through the DAO classes (JDBC).
 *
 * It extends DataManager and overrides save() and load(), so the console dashboards and the
 * Swing screens, which only know the DataManager type, use the database without any change
 * (runtime polymorphism).
 *
 *  - load(): reads every table. On the very first run the database is empty, so the old text
 *            files are imported (or the sample data is created) and saved into the tables.
 *  - save(): one transaction: DELETE removed rows, UPDATE existing rows, INSERT new rows.
 *            Then super.save() writes the text files as a plain-text backup (File I/O).
 */
public class JdbcDataManager extends DataManager {
    private final CampusService service;
    private final UserDAO userDao = new UserDAO();
    private final ClubDAO clubDao = new ClubDAO();
    private final EventDAO eventDao = new EventDAO();
    private final RegistrationDAO registrationDao = new RegistrationDAO();
    private final AnnouncementDAO announcementDao = new AnnouncementDAO();
    private final NoticeDAO noticeDao = new NoticeDAO();

    public JdbcDataManager(FileStore store, CampusService service) {
        super(store, service);
        this.service = service;
    }

    // ======================= SAVE =======================

    @Override
    public void save() throws DataFileException {
        saveToDatabase();
        super.save();                       // text-file backup
    }

    private void saveToDatabase() throws DatabaseException {
        try {
            Connection c = DatabaseManager.getConnection();
            c.setAutoCommit(false);         // everything below is saved together, or not at all
            try {
                writeAll(c);
                c.commit();
            } catch (SQLException | RuntimeException e) {
                c.rollback();               // leave the database exactly as it was
                throw e;
            } finally {
                c.setAutoCommit(true);
            }
        } catch (SQLException e) {
            throw new DatabaseException("Could not save to the database: " + e.getMessage(), e);
        }
    }

    private void writeAll(Connection c) throws SQLException {
        Set<String> oldUsers = userDao.findKeys(c);
        Set<String> oldClubs = clubDao.findKeys(c);
        Set<String> oldEvents = eventDao.findKeys(c);
        Set<Pair<String, String>> oldRegs = registrationDao.findKeys(c);

        // 1. DELETE rows that are gone from memory (children before parents)
        deleteMissing(c, registrationDao, oldRegs, service.registrations.values());
        deleteMissing(c, eventDao, oldEvents, service.events.all());
        deleteMissing(c, clubDao, oldClubs, service.clubs.all());
        noticeDao.deleteAll(c);                  // notices point at users
        deleteMissing(c, userDao, oldUsers, service.users.all());

        // 2. UPDATE or INSERT every row in memory (parents before children)
        for (User u : service.users) {
            userDao.save(c, u, oldUsers);
        }
        for (Club club : service.clubs) {
            clubDao.save(c, club, oldClubs);
        }
        for (Event e : service.events) {
            eventDao.save(c, e, oldEvents);
        }
        for (Registration r : service.registrations.values()) {
            registrationDao.save(c, r, oldRegs);
        }

        // 3. tables that are rewritten on every save
        clubDao.saveMembers(c, service.clubs);
        eventDao.saveWaitlistsAndRatings(c, service.events);
        announcementDao.replaceAll(c, service.announcements);
        noticeDao.replaceAll(c, service.users);
    }

    /** Generic method: deletes every row whose key is no longer among the live items. */
    private static <T, K> void deleteMissing(Connection c, Dao<T, K> dao, Set<K> oldKeys,
                                             Collection<T> live) throws SQLException {
        Set<K> liveKeys = new HashSet<>();
        for (T item : live) {
            liveKeys.add(dao.keyOf(item));
        }
        for (K key : oldKeys) {
            if (!liveKeys.contains(key)) {
                dao.delete(c, key);
            }
        }
    }

    // ======================= LOAD =======================

    @Override
    public void load() throws AppException {
        String table = "users";
        try {
            Connection c = DatabaseManager.getConnection();
            if (userDao.count(c) == 0) {
                // first run with the database: import the text files (or create the sample
                // data) exactly as before, then copy everything into the tables
                super.load();
                save();
                return;
            }
            for (User u : userDao.findAll(c)) {
                service.users.add(u);
            }
            table = "clubs";
            for (Club club : clubDao.findAll(c)) {
                service.clubs.add(club);
            }
            table = "events";
            for (Event e : eventDao.findAll(c)) {
                service.events.add(e);
            }
            table = "registrations";
            for (Registration r : registrationDao.findAll(c)) {
                service.putRegistration(r);
                if (r.getStatus().holdsSeat()) {
                    service.events.find(r.getEventId()).restoreSeat(r.getStudentId());
                }
            }
            table = "announcements";
            service.announcements.addAll(announcementDao.findAll(c));
            table = "notices";
            for (Pair<String, String> notice : noticeDao.findAllOldestFirst(c)) {
                service.users.find(notice.getFirst()).receive(notice.getSecond());
            }
        } catch (SQLException e) {
            throw new DatabaseException("Could not read table " + table + ": " + e.getMessage(), e);
        } catch (RuntimeException e) {
            // stop here: continuing and saving would overwrite the rows we could not read
            throw new DatabaseException("Damaged data in table " + table + " (" + e + ")", e);
        }
    }
}
