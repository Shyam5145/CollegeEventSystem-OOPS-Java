-- College Event & Club Management System: database schema (SQLite)
-- The app creates these tables automatically (database/DatabaseConnection.java).
-- This file is the same SQL, kept for the report and for inspecting data/college.db.

PRAGMA foreign_keys = ON;

CREATE TABLE IF NOT EXISTS users (
    id            TEXT PRIMARY KEY,                 -- A001, C001, S001 ...
    role          TEXT NOT NULL CHECK (role IN ('ADMIN','COORDINATOR','STUDENT')),
    name          TEXT NOT NULL,
    email         TEXT NOT NULL,
    password_hash TEXT NOT NULL,                    -- salted SHA-256, never the password
    year          INTEGER CHECK (year BETWEEN 1 AND 4),   -- students only
    section       TEXT                                     -- students only
);

CREATE TABLE IF NOT EXISTS clubs (
    id             TEXT PRIMARY KEY,                -- K001 ...
    name           TEXT NOT NULL,
    description    TEXT NOT NULL,
    coordinator_id TEXT NOT NULL REFERENCES users(id),
    status         TEXT NOT NULL CHECK (status IN ('PENDING','APPROVED','REJECTED'))
);

-- many-to-many: students <-> clubs
CREATE TABLE IF NOT EXISTS club_members (
    club_id    TEXT NOT NULL REFERENCES clubs(id) ON DELETE CASCADE,
    student_id TEXT NOT NULL REFERENCES users(id),
    PRIMARY KEY (club_id, student_id)
);

-- club_id NULL = college-wide event
CREATE TABLE IF NOT EXISTS events (
    id         TEXT PRIMARY KEY,                    -- E001 ...
    name       TEXT NOT NULL,
    club_id    TEXT REFERENCES clubs(id) ON DELETE CASCADE,
    category   TEXT NOT NULL,
    event_date TEXT NOT NULL,                       -- ISO date, yyyy-mm-dd
    venue      TEXT NOT NULL,
    capacity   INTEGER NOT NULL CHECK (capacity > 0),
    fee        REAL NOT NULL DEFAULT 0 CHECK (fee >= 0)
);

-- many-to-many: students <-> events, with a status
CREATE TABLE IF NOT EXISTS registrations (
    student_id TEXT NOT NULL REFERENCES users(id),
    event_id   TEXT NOT NULL REFERENCES events(id) ON DELETE CASCADE,
    status     TEXT NOT NULL,                       -- REGISTERED, WAITLISTED, CANCELLED, ATTENDED, ABSENT
    PRIMARY KEY (student_id, event_id)
);

CREATE TABLE IF NOT EXISTS event_waitlist (
    event_id   TEXT NOT NULL REFERENCES events(id) ON DELETE CASCADE,
    position   INTEGER NOT NULL,                    -- 1 = next to get a seat
    student_id TEXT NOT NULL REFERENCES users(id),
    PRIMARY KEY (event_id, student_id)
);

CREATE TABLE IF NOT EXISTS event_ratings (
    event_id   TEXT NOT NULL REFERENCES events(id) ON DELETE CASCADE,
    student_id TEXT NOT NULL REFERENCES users(id),
    stars      INTEGER NOT NULL CHECK (stars BETWEEN 1 AND 5),
    PRIMARY KEY (event_id, student_id)
);

-- club_id NULL = college-wide announcement
CREATE TABLE IF NOT EXISTS announcements (
    id        INTEGER PRIMARY KEY AUTOINCREMENT,
    club_id   TEXT REFERENCES clubs(id) ON DELETE CASCADE,
    posted_on TEXT NOT NULL,
    message   TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS notices (
    id       INTEGER PRIMARY KEY AUTOINCREMENT,
    user_id  TEXT NOT NULL REFERENCES users(id),
    position INTEGER NOT NULL,                      -- 0 = newest
    message  TEXT NOT NULL
);

-- Relationships (for the ER diagram)
--   users 1 --- * clubs           (coordinator_id)
--   clubs * --- * users           (club_members)
--   clubs 1 --- * events          (club_id)
--   users * --- * events          (registrations, event_waitlist, event_ratings)
--   clubs 1 --- * announcements   (club_id)
--   users 1 --- * notices         (user_id)
