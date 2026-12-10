# College Event & Club Management System

![Java 11+](https://img.shields.io/badge/Java-11%2B-E76F00?style=for-the-badge&logo=openjdk&logoColor=white)
![Java Swing](https://img.shields.io/badge/Java_Swing-GUI-2563EB?style=for-the-badge)
![SQLite](https://img.shields.io/badge/SQLite-Database-003B57?style=for-the-badge&logo=sqlite&logoColor=white)
![JDBC](https://img.shields.io/badge/JDBC-Connectivity-9333EA?style=for-the-badge)
![OOPS](https://img.shields.io/badge/OOPS-Concepts-15803D?style=for-the-badge)
![Multithreading](https://img.shields.io/badge/Multithreading-Concurrency-4B5563?style=for-the-badge)
![Tests](https://img.shields.io/badge/Tests-45_passed-16A34A?style=for-the-badge)

A Java-based College Event & Club Management System built using Object-Oriented Programming (OOP) principles, Java Swing, JDBC and SQLite. The application provides role-based dashboards for administrators, club coordinators and students to manage college events, clubs, registrations, attendance and announcements.
Needs **JDK 11 or newer**. One library: the SQLite JDBC driver in `lib/` (already included).

## Table of Contents

- [Features](#features)
- [Application Screenshots](#application-screenshots)
- [Getting Started](#getting-started)
- [Run Options](#run-it)
- [Project Structure](#project-structure)
- [OOPS Syllabus Map](#syllabus-map-show-this-to-your-examiner)
- [Object Lifecycle & Garbage Collection](#object-lifecycle-and-garbage-collection)
- [5-Minute Demo Script](#5-minute-demo-script)
- [Likely Viva Questions](#likely-viva-questions)
- [Known Limitations](#known-limitations-good-future-scope-points)
- [Swing GUI](#swing-gui-package-gui)
- [Database & JDBC](#database--jdbc-package-db-servicesjdbcdatamanager)
- [Testing](#testing-folder-test-junit-5)
- [About This Project](#about-this-project)

## Features

| Administrator | Coordinator | Student |
|---|---|---|
| Manage clubs (create, edit, delete) | Manage club events (create, edit, change capacity) | Discover and search events by keyword and category |
| Approve or reject club requests | Manage participants | Register for events |
| Manage users (add coordinators, view students) | Mark attendance (present / absent) | Join waiting lists when an event is full |
| Generate activity reports and run SQL queries | Post announcements to club members | Cancel registrations |
| Undo the last operation | Manage club activities and request new clubs | Rate completed events (1 to 5 stars) |

**Highlights**
- **Automatic waiting-list promotion:** when a student cancels, the first student in the queue gets the seat and is notified.
- **Persistent database storage:** all data is saved in SQLite through JDBC, inside one transaction, with a plain-text backup.
- **Multithreading:** notifications are delivered by a background thread, seat booking is `synchronized` so two students can never take the same last seat, and the GUI stays responsive with `SwingWorker`.
- **Exception handling:** 9 custom exceptions (for example `EventFullException`, `DuplicateRegistrationException`) are shown to the user as clear error dialogs.
- **Role-based access:** each user sees only the screens and actions their role allows.

## Application screenshots

### Login screen
![Login screen](screenshots/login.png)

### Administrator dashboard
![Administrator dashboard](screenshots/admin.png)

### Student dashboard
![Student dashboard](screenshots/student.png)

### Coordinator dashboard
![Coordinator dashboard](screenshots/coordinator.png)

### Event registration
![Event registration](screenshots/event-registration.png)

### Club management
![Club management](screenshots/clubs.png)

### SQL reports (JDBC queries)
![SQL reports](screenshots/sql-reports.png)

### Multithreading demonstration
10 student threads race for 3 seats; `synchronized` registration lets exactly 3 succeed.
![Multithreading demonstration](screenshots/multithreading.png)

## Getting Started

### Prerequisites

- Java Development Kit (JDK) 11 or newer
- Git

### Clone the Repository

```bash
git clone https://github.com/Shyam5145/CollegeEventSystem-OOPS-Java.git
cd CollegeEventSystem-OOPS-Java
```

### Run the Application

Windows:

```powershell
.\run.bat
```

Linux / macOS:

```bash
sh run.sh
```

## Run it
| System | Command |
|---|---|
| Windows | `run.bat` |
| Linux / macOS | `sh run.sh` |
| Multithreading demo only | add `--demo` |
| Different data folder | add `--data mydata` |

In IntelliJ or Eclipse: mark `src` as the source folder, add `lib/sqlite-jdbc-3.47.1.0.jar` as a library, and run `gui.GuiMain` (or `main.Main`).

### Sample logins (created on first run)
| Role | ID | Password |
|---|---|---|
| Administrator | A001 | admin123 |
| Coordinator | C001 (Coding Club), C002 (Cultural Club) | coord123 |
| Student | S001, S002 | stud123 |

Delete the `data` folder to start again. (Deleting only `data/college.db` re-imports the text files.)

## Project structure
```
CollegeEventSystem/
├── src/
│   ├── gui/          Swing user interface: MainFrame, AppShell, 15 pages, DataTable, dialogs
│   │                 (GuiMain = entry point)
│   ├── main/         Console application: Main, Dashboard (abstract),
│   │                 Admin/Coordinator/StudentDashboard
│   ├── models/       Entity classes: User, Student, Staff, ClubCoordinator, Administrator,
│   │                 Club, Event, Registration, Announcement, 4 enums
│   ├── services/     Business logic: CampusService (rules), DataManager + JdbcDataManager
│   │                 (save/load), NotificationDispatcher, RegistrationTask, ConcurrencyDemo
│   ├── db/           Database and DAO classes: DatabaseManager (JDBC connection + tables),
│   │                 Dao<T,K>, UserDAO, ClubDAO, EventDAO, RegistrationDAO,
│   │                 AnnouncementDAO, NoticeDAO, ReportQueries
│   ├── interfaces/   OOP interfaces: Identifiable, Manageable, Registrable, Notifiable
│   ├── exceptions/   Custom exceptions: AppException and its 8 subclasses
│   └── utilities/    Helper classes: Repository<T>, Pair<K,V>, StringUtils, FileStore, ConsoleInput
├── test/             JUnit 5 tests (45), one class per module
├── lib/              sqlite-jdbc driver (JDBC) and JUnit 5 (tests)
├── sql/              Database schema: schema.sql
├── screenshots/      Application screenshots used in this README
├── .vscode/          VS Code run configurations and library setup
├── run.bat           Build and run on Windows
├── run.sh            Build and run on Linux / macOS
├── run-tests.bat / run-tests.sh   Run all tests
├── .gitignore
└── README.md
```
`data/` (the SQLite database and text backups) and `out/` (compiled classes) are created when the
app runs and are not stored in the repository.

```
User (abstract)                      AppException
 |-- Student                          |-- EventFullException
 |-- Staff (abstract)                 |-- DuplicateRegistrationException
      |-- ClubCoordinator             |-- InvalidStudentException
      |-- Administrator (final)       |-- ClubNotFoundException
                                      |-- InvalidLoginException
Event implements Manageable,          |-- InvalidOperationException
                 Registrable          |-- DataFileException
Club  implements Manageable
```

## Syllabus map (show this to your examiner)

### Unit 1: Classes and methods
| Topic | Where |
|---|---|
| int, float, double, char, boolean | `Event.capacity`, `Event.averageRating()`, `Event.fee`, `Student.section`, `NotificationDispatcher.running` |
| Type casting | `(float) total / count` in `Event.averageRating()` |
| One-dimensional array | `Event.ratings` |
| Constructors, `this`, `this(...)` | `User`, `Student` |
| Method overloading | `CampusService.registerStudent`, `createEvent`, `register` |
| Objects as parameters / return values | `CampusService.register(Student, Event)`, `createEvent` returns `Event` |
| private, public, protected, default | `User` (private/protected/public), `UndoAction` and repositories in `CampusService` (default) |
| static, final | `Student.objectsCreated`, `Event.MAX_CAPACITY` |
| Command-line arguments | `Main.main` (`--demo`, `--data`) |
| Stack | `CampusService.undoStack` (admin "Undo last action") |
| Garbage collection | See "Object lifecycle" below |

### Unit 2: Inheritance, packages, interfaces
| Topic | Where |
|---|---|
| Single / multilevel / hierarchical | `Student -> User` / `ClubCoordinator -> Staff -> User` / `Student` and `Staff` both extend `User` |
| `super`, overriding | `getProfile()` in every `User` subclass |
| Abstract classes | `User`, `Staff`, `Dashboard` |
| Dynamic method dispatch | `Dashboard.run()` calls `menu()` and `handle()` of the real subclass |
| final class / final method | `Administrator` / `User.getId()`, `Dashboard.run()` |
| Packages and imports | the eight packages under `src` (gui, main, models, services, db, interfaces, exceptions, utilities) |
| default, static, private interface methods | `Manageable` (all three), `Notifiable`, `Registrable` |

### Unit 3: Exceptions and strings
| Topic | Where |
|---|---|
| try, multiple catch, nested try | `Dashboard.run()` |
| finally | `Dashboard.run()`, `FileStore.readLines()` |
| throw, throws | `Event.register()` |
| Built-in exceptions | `NumberFormatException`, `DateTimeParseException`, `IOException` |
| User-defined exceptions | package `exceptions` |
| String constructors | `new String(bytes, UTF_8)` in `FileStore`, `new String(char[])` in `StringUtils` |
| length, charAt, substring, indexOf | `StringUtils.isValidEmail`, `formatAnnouncement`, `Club.getSummary` |
| Comparison | `equals`/`equalsIgnoreCase` in `login`, `compareTo` in `students()` |
| Modification | `trim`, `replace`, `concat`, `toUpperCase`, `StringBuilder` in `StringUtils` |
| Search | `CampusService.search()` |

### Unit 4: Threads, I/O, enums, wrappers
| Topic | Where |
|---|---|
| extends Thread | `NotificationDispatcher` |
| implements Runnable | `RegistrationTask` |
| Main thread, multiple threads, isAlive, join, priority | `ConcurrencyDemo` |
| Synchronization, wait/notifyAll | `Event`, `NotificationDispatcher` |
| FileInput/OutputStream, Buffered streams | `FileStore` |
| Enums | `Role`, `EventCategory` (with constructor), `RegistrationStatus`, `ClubStatus` |
| Integer, Double, Boolean, autoboxing | `activityReport()`, `markAttendance()`, `ConsoleInput.amount()` |

### Unit 5: Generics and collections
| Topic | Where |
|---|---|
| Generic class, one type parameter (bounded) | `Repository<T extends Identifiable>` |
| Generic class, two type parameters | `Pair<K, V>` (registration key) |
| Generic method | `Dashboard.printAll` |
| ArrayList | `Repository.items` (users, clubs, events) |
| LinkedList + Queue | `Event.waitlist`, notification queue, `User.inbox` |
| HashSet | `Club.memberIds` |
| TreeSet | `sortedEventNames()`, `getSortedMemberIds()` |
| HashMap | `Repository.index` (ID to object) |
| TreeMap | `clubsByName()`, `eventsByDate()` |
| Iterator | `Repository.remove()`, `removeEvent()`, `printAll()` |

## Object lifecycle and garbage collection
`new Event(...)` creates an object on the heap; the repository holds a reference to it.
Deleting the event removes that reference, but an admin's undo stack still holds one, so the
object stays alive. After logout the stack is cleared, nothing can reach the object, and it
becomes **eligible** for garbage collection. The JVM decides when to reclaim it. The event in
`ConcurrencyDemo` becomes eligible as soon as the method and its threads finish.

## 5-minute demo script
1. `--demo`: 10 students, 3 seats, exactly 3 succeed.
2. S001 registers for E001 (2 seats), then S002 does the same.
3. Sign up a new student, register for E001, accept the waiting list.
4. Login as S001, cancel E001. Login as the new student: promoted, with a notification.
5. S001 rates E005 (the finished quiz).
6. Admin deletes club K001, views events, chooses Undo, views events again.
7. Exit, restart, and show that the data is still there.

## Likely viva questions
- **Why is `Event.register` synchronized?** The "is it full?" check and the "add" must happen
  as one step, or two threads could both take the last seat.
- **`start()` or `run()`?** `start()` creates a new thread; calling `run()` runs on the current one.
- **Abstract class or interface?** `User` shares fields and constructors, so it is a class.
  `Registrable` is only a capability, and a class can implement several interfaces.
- **Checked or unchecked exceptions?** Ours extend `Exception`, so they are checked and the
  compiler forces callers to deal with them.
- **Why override `equals` and `hashCode` in `Pair`?** It is a `HashMap` key; two pairs with the
  same IDs must be treated as the same key.
- **HashMap or TreeMap?** HashMap for fast lookup, TreeMap when sorted order matters.
- **Does thread priority guarantee order?** No, it is only a hint to the scheduler.

## Known limitations (good "future scope" points)
- SQLite allows many connections and concurrent readers, but only one writer at a time, and the
  database file lives on one PC. A server database (such as MySQL) would suit many users on many PCs.
- In the console version, passwords are visible while typed (it reads input with `Scanner`); the
  Swing GUI hides them with `JPasswordField`. Passwords are stored as salted SHA-256 hashes, not a
  slow password hash such as bcrypt.
- One running copy at a time (the database saves every change as one transaction).
- Undo covers the admin's club and event create, update, delete and club approval, until logout.
- Event fees are recorded and totalled, not collected.

## Swing GUI (package `gui`)

Run `run.bat` (Windows) or `./run.sh` to open the GUI. `--console` starts the original console app, `--demo` the thread demo, `--data FOLDER` picks the data folder.
Demo logins are the same as above (A001/admin123, C001/coord123, S001/stud123).

The GUI reuses `CampusService`, `DataManager`, the models and the exceptions. Only one backend change: a read-only `announcements()` getter in `CampusService`.
All backend calls go through `gui.Async` (a `SwingWorker` that locks, runs the call off the EDT, then saves), so the window stays responsive while data is loaded and saved. Custom exceptions are shown as dialogs by `gui.Messages`.

## Database & JDBC (package `db`, `services.JdbcDataManager`)

Data is stored in an **SQLite** database, `data/college.db`, through **JDBC**. SQLite needs no
server: the driver jar in `lib/` is all that is required, and the tables are created on the first run.

| Topic | Where |
|---|---|
| JDBC driver and connection | `DatabaseManager`: `Class.forName("org.sqlite.JDBC")` in a static block, shared `getConnection()` with `DriverManager.getConnection("jdbc:sqlite:data/college.db")` |
| Database and table creation | `DatabaseManager.createTables()` (same SQL in `sql/schema.sql`) |
| DAO pattern | one DAO class per table; `UserDAO`, `ClubDAO`, `EventDAO`, `RegistrationDAO` implement the generic `Dao<T, K>` interface |
| Tables and relationships | 9 tables; primary keys, composite keys, `FOREIGN KEY ... REFERENCES`, `ON DELETE CASCADE`, `CHECK` constraints |
| PreparedStatement | every query in the DAOs and `ReportQueries` (`?` parameters, `addBatch`/`executeBatch`) |
| Create | `insert()` in each DAO: `INSERT INTO users ... VALUES (?, ...)` |
| Read | `findAll()` in each DAO: `SELECT ... FROM ...` + `ResultSet` |
| Update | `update()` in each DAO: `UPDATE ... SET ... WHERE id = ?` |
| Delete | `delete()` in each DAO: `DELETE FROM ... WHERE id = ?` (deleting a club cascades to its events) |
| Transactions | `setAutoCommit(false)`, `commit()`, `rollback()` in `JdbcDataManager.saveToDatabase()` |
| SQL queries (JOIN, LEFT JOIN, GROUP BY, HAVING, sub-query, UNION, CASE) | `ReportQueries.Query`, shown in the GUI: **Admin, Activity Reports, SQL queries** |
| ResultSetMetaData | `ReportQueries.run()` reads column names at runtime |
| Exception handling | `SQLException` wrapped in the user-defined `DatabaseException` |
| Polymorphism | `JdbcDataManager extends DataManager` and overrides `save()`/`load()`, so no screen had to change |
| Generics / default method | `Dao<T, K>`, its `default save()` (UPDATE or INSERT), generic `JdbcDataManager.deleteMissing()` |

How it works:
- **First run**: the database is empty, so the existing text files are imported (or sample data is
  created) and copied into the tables.
- **After that**: `load()` reads only from the database. `save()` updates the database in one
  transaction, then writes the text files as a readable backup (File I/O).
- To look inside the database, open `data/college.db` in *DB Browser for SQLite* or run
  `sqlite3 data/college.db "SELECT * FROM events;"`.

Viva questions:
- **Why PreparedStatement and not Statement?** It is compiled once, and the `?` values are
  sent separately as parameters, so a typed value is treated as data and cannot change the SQL
  command. This protects parameter values against SQL injection.
- **Why a transaction?** A save touches many tables. If one statement fails, `rollback()` undoes the
  rest, so the database is never half-saved.
- **Why is a college-wide event's `club_id` NULL?** "COLLEGE" is not a row in `clubs`, so storing it
  would break the foreign key. NULL means "no club".

## Testing (folder `test`, JUnit 5)

The `test` folder holds 45 automated JUnit 5 tests. To run them and reproduce the results:

| System | Command |
|---|---|
| Windows | `run-tests.bat` |
| Linux / macOS | `sh run-tests.sh` |
| VS Code | open the Testing panel (flask icon) and press Run All |

JUnit is included in `lib/junit-platform-console-standalone-1.10.2.jar`, so nothing has to be installed.
Each test uses its own temporary folder, so your `data` folder is never touched. The script prints
every test and a summary ending in `45 tests successful`.

| Test class | What it checks | Tests |
|---|---|---|
| `utilities.StringUtilsTest` | email validation, title case, announcement format, password hashing, encode/decode | 6 |
| `utilities.RepositoryTest` | generic repository: add, find, remove, duplicate IDs, next ID; Pair as a map key | 6 |
| `models.EventTest` | seats, full event, duplicates, waiting-list order, ratings, 10 threads racing for 3 seats | 6 |
| `services.CampusServiceTest` | login, sign-up validation, registration, waiting-list promotion, rating rules, permissions, undo | 14 |
| `db.DaoTest` | CRUD in every DAO, primary key, foreign key, CHECK constraint, ON DELETE CASCADE | 9 |
| `services.JdbcDataManagerTest` | integration: changes are saved to SQLite and loaded back correctly | 5 |
| **Total** | | **45, all passing** |

## About This Project

This project was developed as part of an Object-Oriented Programming (OOPS) academic project to
demonstrate the practical application of Java programming, GUI development, multithreading,
collections, exception handling and database integration.

The included credentials and sample records are intended for demonstration purposes only.
