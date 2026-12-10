package services;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.Stack;
import java.util.TreeMap;
import java.util.TreeSet;

import exceptions.AppException;
import exceptions.ClubNotFoundException;
import exceptions.DuplicateRegistrationException;
import exceptions.EventFullException;
import exceptions.InvalidLoginException;
import exceptions.InvalidOperationException;
import exceptions.InvalidStudentException;
import interfaces.Manageable;
import models.Administrator;
import models.Announcement;
import models.Club;
import models.ClubCoordinator;
import models.ClubStatus;
import models.Event;
import models.EventCategory;
import models.Registration;
import models.RegistrationStatus;
import models.Role;
import models.Student;
import models.User;
import utilities.Pair;
import utilities.Repository;
import utilities.StringUtils;

/** All business rules. The menus only read input and call these methods. */
public class CampusService {
    final Repository<User> users = new Repository<>();       // default access:
    final Repository<Club> clubs = new Repository<>();       // visible to DataManager
    final Repository<Event> events = new Repository<>();
    final Map<Pair<String, String>, Registration> registrations = new LinkedHashMap<>();
    final List<Announcement> announcements = new ArrayList<>();

    private final Stack<UndoAction> undoStack = new Stack<>();
    private final NotificationDispatcher dispatcher;

    public CampusService(NotificationDispatcher dispatcher) {
        this.dispatcher = dispatcher;
    }

    // ================= Accounts =================

    /** Overloaded: year and section default to 1 and 'A'. */
    public Student registerStudent(String name, String email, String password) throws AppException {
        return registerStudent(name, email, password, 1, 'A');
    }

    public Student registerStudent(String name, String email, String password,
                                   int year, char section) throws AppException {
        validateAccount(name, email, password);
        if (year < 1 || year > 4) {
            throw new InvalidStudentException("Year must be 1 to 4");
        }
        if (!Character.isLetter(section)) {
            throw new InvalidStudentException("Section must be a letter");
        }
        String id = users.nextId('S');
        Student student = new Student(id, StringUtils.toTitleCase(name), email.toLowerCase(),
                StringUtils.hashPassword(id, password), year, Character.toUpperCase(section));
        users.add(student);
        return student;
    }

    public ClubCoordinator addCoordinator(User actor, String name, String email, String password)
            throws AppException {
        requireAdmin(actor);
        validateAccount(name, email, password);
        String id = users.nextId('C');
        ClubCoordinator coordinator = new ClubCoordinator(id, StringUtils.toTitleCase(name),
                email.toLowerCase(), StringUtils.hashPassword(id, password));
        users.add(coordinator);
        return coordinator;
    }

    private void validateAccount(String name, String email, String password) throws AppException {
        if (!Manageable.isValidName(name)) {
            throw new InvalidStudentException("Name needs at least 3 characters");
        }
        if (!StringUtils.isValidEmail(email)) {
            throw new InvalidStudentException("Invalid email address: " + email);
        }
        if (password.length() < 6) {
            throw new InvalidStudentException("Password needs at least 6 characters");
        }
        for (User user : users) {
            if (user.getEmail().equalsIgnoreCase(email)) {
                throw new DuplicateRegistrationException("An account already uses " + email);
            }
        }
    }

    public User login(String idOrEmail, String password) throws InvalidLoginException {
        for (User user : users) {
            if (user.getId().equalsIgnoreCase(idOrEmail) || user.getEmail().equalsIgnoreCase(idOrEmail)) {
                if (user.getPasswordHash().equals(StringUtils.hashPassword(user.getId(), password))) {
                    return user;
                }
                break;
            }
        }
        // same message for both cases, so nobody can probe which accounts exist
        throw new InvalidLoginException("Wrong ID/email or password");
    }

    public List<Student> students() {
        List<Student> result = new ArrayList<>();
        for (User user : users) {
            if (user instanceof Student) {
                result.add((Student) user);      // downcasting a reference
            }
        }
        result.sort((a, b) -> a.getId().compareTo(b.getId()));   // compare student IDs
        return result;
    }

    public List<ClubCoordinator> coordinators() {
        List<ClubCoordinator> result = new ArrayList<>();
        for (User user : users) {
            if (user instanceof ClubCoordinator) {
                result.add((ClubCoordinator) user);
            }
        }
        return result;
    }

    public User findUser(String id) {
        return users.find(id);
    }

    public Student findStudent(String id) throws InvalidStudentException {
        User user = users.find(id);
        if (!(user instanceof Student)) {
            throw new InvalidStudentException("No student with ID " + id);
        }
        return (Student) user;
    }

    // ================= Clubs =================

    /** A coordinator's request starts as PENDING; an admin's club is APPROVED at once. */
    public Club createClub(User actor, String name, String description, String coordinatorId)
            throws AppException {
        if (actor.getRole() == Role.STUDENT) {
            throw new InvalidOperationException("Students cannot create clubs");
        }
        String owner = actor.getRole() == Role.ADMIN ? coordinatorId : actor.getId();
        if (!(users.find(owner) instanceof ClubCoordinator)) {
            throw new InvalidOperationException("No coordinator with ID " + owner);
        }
        checkClubName(name, null);
        ClubStatus status = actor.getRole() == Role.ADMIN ? ClubStatus.APPROVED : ClubStatus.PENDING;
        Club club = new Club(clubs.nextId('K'), name.trim(), description.trim(), owner, status);
        clubs.add(club);
        remember(actor, "create club " + club.getName(), () -> clubs.remove(club.getId()));
        return club;
    }

    private void checkClubName(String name, Club current) throws AppException {
        if (!Manageable.isValidName(name)) {
            throw new InvalidOperationException("Club name needs at least 3 characters");
        }
        for (Club club : clubs) {
            if (club != current && club.getName().equalsIgnoreCase(name.trim())) {
                throw new DuplicateRegistrationException("A club named " + name + " already exists");
            }
        }
    }

    public void updateClub(User actor, String clubId, String name, String description)
            throws AppException {
        Club club = findClub(clubId);
        requireManager(actor, clubId);
        String oldName = club.getName();
        String oldDescription = club.getDescription();
        if (!name.isEmpty()) {
            checkClubName(name, club);
            club.setName(name.trim());
        }
        if (!description.isEmpty()) {
            club.setDescription(description.trim());
        }
        remember(actor, "update club " + oldName, () -> {
            club.setName(oldName);
            club.setDescription(oldDescription);
        });
    }

    public void reviewClub(User actor, String clubId, boolean approve) throws AppException {
        requireAdmin(actor);
        Club club = findClub(clubId);
        if (club.getStatus() != ClubStatus.PENDING) {
            throw new InvalidOperationException("That club is not waiting for approval");
        }
        club.setStatus(approve ? ClubStatus.APPROVED : ClubStatus.REJECTED);
        remember(actor, "review of " + club.getName(), () -> club.setStatus(ClubStatus.PENDING));
        notifyUser(club.getCoordinatorId(), "Admin", "Your club " + club.getName()
                + " was " + club.getStatus().name().toLowerCase());
    }

    public void deleteClub(User actor, String clubId) throws AppException {
        requireAdmin(actor);
        Club club = findClub(clubId);
        List<Runnable> restores = new ArrayList<>();
        for (Event event : events.all()) {          // all() is a copy, safe to remove from
            if (event.getClubId().equals(clubId)) {
                restores.add(removeEvent(event));
            }
        }
        List<Announcement> removedNews = new ArrayList<>();
        Iterator<Announcement> iterator = announcements.iterator();
        while (iterator.hasNext()) {
            Announcement item = iterator.next();
            if (item.getClubId().equals(clubId)) {   // else a reused club ID would inherit it
                removedNews.add(item);
                iterator.remove();
            }
        }
        clubs.remove(clubId);
        remember(actor, "delete club " + club.getName(), () -> {
            clubs.add(club);
            announcements.addAll(removedNews);
            for (Runnable restore : restores) {
                restore.run();
            }
        });
    }

    public Club findClub(String clubId) throws ClubNotFoundException {
        Club club = clubs.find(clubId);
        if (club == null) {
            throw new ClubNotFoundException("No club with ID " + clubId);
        }
        return club;
    }

    /** TreeMap keeps the clubs sorted by name. */
    public TreeMap<String, Club> clubsByName() {
        TreeMap<String, Club> sorted = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        for (Club club : clubs) {
            sorted.put(club.getName(), club);
        }
        return sorted;
    }

    public void joinClub(Student student, String clubId) throws AppException {
        Club club = findClub(clubId);
        if (club.getStatus() != ClubStatus.APPROVED) {
            throw new ClubNotFoundException("That club is not open for members");
        }
        club.addMember(student.getId());
        notifyUser(club.getCoordinatorId(), club.getName(), student.getName() + " joined your club");
    }

    // ================= Events =================

    /** Overloaded: a free event needs no fee argument. */
    public Event createEvent(User actor, String clubId, String name, EventCategory category,
                             LocalDate date, String venue, int capacity) throws AppException {
        return createEvent(actor, clubId, name, category, date, venue, capacity, 0.0);
    }

    public Event createEvent(User actor, String clubId, String name, EventCategory category,
                             LocalDate date, String venue, int capacity, double fee)
            throws AppException {
        if (!clubId.equals(Announcement.COLLEGE)
                && findClub(clubId).getStatus() != ClubStatus.APPROVED) {
            throw new InvalidOperationException("The club must be approved first");
        }
        requireManager(actor, clubId);
        checkEventDetails(name, date);
        checkCapacity(capacity);
        Event event = new Event(events.nextId('E'), name.trim(), clubId, category, date,
                venue.trim(), capacity, fee);
        events.add(event);
        remember(actor, "create event " + event.getName(), () -> removeEvent(event));
        return event;
    }

    private void checkEventDetails(String name, LocalDate date) throws InvalidOperationException {
        if (!Manageable.isValidName(name)) {
            throw new InvalidOperationException("Event name needs at least 3 characters");
        }
        if (date.isBefore(LocalDate.now())) {
            throw new InvalidOperationException("The date cannot be in the past");
        }
    }

    private void checkCapacity(int capacity) throws InvalidOperationException {
        if (capacity < 1 || capacity > Event.MAX_CAPACITY) {
            throw new InvalidOperationException("Capacity must be 1 to " + Event.MAX_CAPACITY);
        }
    }

    /** Blank name or venue, or a null date, keeps the old value. */
    public void updateEvent(User actor, String eventId, String name, LocalDate date, String venue)
            throws AppException {
        Event event = findEvent(eventId);
        requireManager(actor, event.getClubId());
        String oldName = event.getName();
        LocalDate oldDate = event.getDate();
        String oldVenue = event.getVenue();
        String newName = name.isEmpty() ? oldName : name.trim();
        LocalDate newDate = date == null ? oldDate : date;
        if (date != null || !name.isEmpty()) {
            checkEventDetails(newName, date == null ? LocalDate.now() : date);
        }
        event.update(newName, newDate, venue.isEmpty() ? oldVenue : venue.trim());
        remember(actor, "update event " + oldName, () -> event.update(oldName, oldDate, oldVenue));
        for (String studentId : event.getParticipantIds()) {
            notifyUser(studentId, "Events", event.getName() + " is on " + event.getDate()
                    + " at " + event.getVenue());
        }
    }

    public void changeCapacity(User actor, String eventId, int capacity) throws AppException {
        Event event = findEvent(eventId);
        requireManager(actor, event.getClubId());
        checkCapacity(capacity);
        if (capacity < event.getRegisteredCount()) {
            throw new InvalidOperationException(event.getRegisteredCount()
                    + " students are registered; capacity cannot go below that");
        }
        event.setCapacity(capacity);
        if (!event.isPast()) {
            promoteWaiting(event);
        }
    }

    public void deleteEvent(User actor, String eventId) throws AppException {
        Event event = findEvent(eventId);
        requireManager(actor, event.getClubId());
        List<String> affected = event.getParticipantIds();
        Runnable restore = removeEvent(event);
        remember(actor, "delete event " + event.getName(), restore);
        for (String studentId : affected) {
            notifyUser(studentId, "Events", event.getName() + " has been cancelled");
        }
    }

    /** Removes an event and its registrations; returns the action that puts them back. */
    private Runnable removeEvent(Event event) {
        List<Registration> removed = new ArrayList<>();
        Iterator<Registration> iterator = registrations.values().iterator();
        while (iterator.hasNext()) {
            Registration registration = iterator.next();
            if (registration.getEventId().equals(event.getId())) {
                removed.add(registration);
                iterator.remove();
            }
        }
        events.remove(event.getId());
        return () -> {
            events.add(event);
            for (Registration registration : removed) {
                putRegistration(registration);
            }
        };
    }

    public Event findEvent(String eventId) throws InvalidOperationException {
        Event event = events.find(eventId);
        if (event == null) {
            throw new InvalidOperationException("No event with ID " + eventId);
        }
        return event;
    }

    /** All events, earliest first. A TreeMap sorts the date keys for us. */
    public List<Event> eventsByDate() {
        TreeMap<LocalDate, List<Event>> byDate = new TreeMap<>();
        for (Event event : events) {
            byDate.computeIfAbsent(event.getDate(), day -> new ArrayList<>()).add(event);
        }
        List<Event> sorted = new ArrayList<>();
        for (List<Event> sameDay : byDate.values()) {
            sorted.addAll(sameDay);
        }
        return sorted;
    }

    public List<Event> upcomingEvents() {
        return search("", null);
    }

    /** Search upcoming events by words in the name or venue, and optionally by category. */
    public List<Event> search(String keyword, EventCategory category) {
        List<Event> result = new ArrayList<>();
        for (Event event : eventsByDate()) {
            boolean textMatches = StringUtils.containsIgnoreCase(event.getName(), keyword)
                    || StringUtils.containsIgnoreCase(event.getVenue(), keyword);
            if (!event.isPast() && textMatches
                    && (category == null || event.getCategory() == category)) {
                result.add(event);
            }
        }
        return result;
    }

    public TreeSet<String> sortedEventNames() {
        TreeSet<String> names = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        for (Event event : events) {
            names.add(event.getName());
        }
        return names;
    }

    public List<Event> eventsManagedBy(User actor) {
        List<Event> result = new ArrayList<>();
        for (Event event : eventsByDate()) {
            if (canManage(actor, event.getClubId())) {
                result.add(event);
            }
        }
        return result;
    }

    // ================= Registration =================

    /** Overloaded: by IDs. */
    public String register(String studentId, String eventId) throws AppException {
        return register(findStudent(studentId), findEvent(eventId));
    }

    /** Overloaded: by objects. Throws EventFullException when no seat is free. */
    public String register(Student student, Event event) throws AppException {
        if (event.isPast()) {
            throw new InvalidOperationException("That event is already over");
        }
        event.register(student.getId());
        putRegistration(new Registration(student.getId(), event.getId(),
                RegistrationStatus.REGISTERED));
        notifyUser(student.getId(), "Events", "Registration confirmed for " + event.getName());
        return "Registered for " + event.getName();
    }

    public int joinWaitlist(Student student, Event event) throws AppException {
        if (event.isPast()) {
            throw new InvalidOperationException("That event is already over");
        }
        int position = event.joinWaitlist(student.getId());
        putRegistration(new Registration(student.getId(), event.getId(),
                RegistrationStatus.WAITLISTED));
        return position;
    }

    public void cancelRegistration(Student student, String eventId) throws AppException {
        Event event = findEvent(eventId);
        Registration registration = findRegistration(student.getId(), eventId);
        if (registration == null || registration.getStatus() == RegistrationStatus.CANCELLED) {
            throw new InvalidOperationException("You are not registered for that event");
        }
        if (event.isPast()) {
            throw new InvalidOperationException("Cannot cancel after the event");
        }
        if (!event.cancel(student.getId())) {
            event.leaveWaitlist(student.getId());
        }
        registration.setStatus(RegistrationStatus.CANCELLED);
        promoteWaiting(event);
    }

    private void promoteWaiting(Event event) {
        String next;
        while ((next = event.promoteNext()) != null) {
            findRegistration(next, event.getId()).setStatus(RegistrationStatus.REGISTERED);
            notifyUser(next, "Events", "A seat opened up. You are now registered for "
                    + event.getName());
        }
    }

    public Registration findRegistration(String studentId, String eventId) {
        return registrations.get(new Pair<>(studentId, eventId));
    }

    void putRegistration(Registration registration) {
        registrations.put(new Pair<>(registration.getStudentId(), registration.getEventId()),
                registration);
    }

    public List<Registration> registrationsOf(String studentId) {
        List<Registration> result = new ArrayList<>();
        for (Registration registration : registrations.values()) {
            if (registration.getStudentId().equals(studentId)) {
                result.add(registration);
            }
        }
        return result;
    }

    public void markAttendance(User actor, String eventId, String studentId, Boolean present)
            throws AppException {
        Event event = findEvent(eventId);
        requireManager(actor, event.getClubId());
        if (event.getDate().isAfter(LocalDate.now())) {
            throw new InvalidOperationException("Attendance opens on the day of the event");
        }
        Registration registration = findRegistration(studentId, eventId);
        if (registration == null || !registration.getStatus().holdsSeat()) {
            throw new InvalidStudentException(studentId + " has no seat in this event");
        }
        // "present" is a Boolean object; it is unboxed here
        registration.setStatus(present ? RegistrationStatus.ATTENDED : RegistrationStatus.ABSENT);
    }

    public void rateEvent(Student student, String eventId, int stars) throws AppException {
        Registration registration = findRegistration(student.getId(), eventId);
        if (registration == null || registration.getStatus() != RegistrationStatus.ATTENDED) {
            throw new InvalidOperationException("Only students who attended can rate an event");
        }
        if (stars < 1 || stars > 5) {
            throw new InvalidOperationException("Rating must be 1 to 5");
        }
        findEvent(eventId).addRating(student.getId(), stars);
    }

    // ================= Announcements =================

    public void announce(User actor, String clubId, String message) throws AppException {
        String source = clubId.equals(Announcement.COLLEGE) ? "College" : findClub(clubId).getName();
        requireManager(actor, clubId);
        String text = StringUtils.formatAnnouncement(message);
        if (text.isEmpty()) {
            throw new InvalidOperationException("The announcement is empty");
        }
        announcements.add(new Announcement(clubId, LocalDate.now(), text));
        for (Student student : students()) {
            if (isFor(student, clubId)) {
                notifyUser(student.getId(), source, text);
            }
        }
    }

    private boolean isFor(Student student, String clubId) {
        if (clubId.equals(Announcement.COLLEGE)) {
            return true;
        }
        Club club = clubs.find(clubId);
        return club != null && club.hasMember(student.getId());
    }

    /** Read-only copy of every announcement, used by the GUI's sent-announcements list. */
    public List<Announcement> announcements() {
        return new ArrayList<>(announcements);
    }

    public List<String> announcementsFor(Student student) {
        List<String> result = new ArrayList<>();
        for (int i = announcements.size() - 1; i >= 0; i--) {   // newest first
            Announcement item = announcements.get(i);
            if (isFor(student, item.getClubId())) {
                Club club = clubs.find(item.getClubId());
                String source = club == null ? "College" : club.getName();
                result.add(item.getDate() + " [" + source + "] " + item.getMessage());
            }
        }
        return result;
    }

    private void notifyUser(String userId, String sender, String message) {
        User user = users.find(userId);
        if (user != null) {
            dispatcher.send(user, sender, message);
        }
    }

    public void flushNotifications() {
        dispatcher.flush();
    }

    // ================= Reports =================

    /** One line per club, plus college-wide totals. */
    public List<String> activityReport() {
        List<String> report = new ArrayList<>();
        for (Club club : clubsByName().values()) {
            int eventCount = 0;
            Integer seats = 0;                  // wrapper type
            Double fees = 0.0;
            for (Event event : events) {
                if (event.getClubId().equals(club.getId())) {
                    eventCount++;
                    seats += event.getRegisteredCount();               // unbox, add, box
                    fees += event.getRegisteredCount() * event.getFee();
                }
            }
            report.add(String.format("%-20s members=%d events=%d registrations=%d fees=Rs.%.2f",
                    club.getName(), club.getSortedMemberIds().size(), eventCount, seats, fees));
        }
        Set<String> activeStudents = new HashSet<>();
        for (Registration registration : registrations.values()) {
            if (registration.getStatus().holdsSeat()) {
                activeStudents.add(registration.getStudentId());
            }
        }
        report.add("Students: " + students().size() + " (" + activeStudents.size()
                + " hold at least one seat), events: " + events.size());
        report.add("Objects created in this run: Student=" + Student.getObjectsCreated()
                + ", Event=" + Event.getObjectsCreated());
        return report;
    }

    // ================= Undo (Stack) =================

    private void remember(User actor, String description, Runnable reverse) {
        if (actor instanceof Administrator) {
            undoStack.push(new UndoAction(description, reverse));
        }
    }

    public String undo(User actor) throws AppException {
        requireAdmin(actor);
        if (undoStack.isEmpty()) {
            throw new InvalidOperationException("Nothing to undo");
        }
        UndoAction last = undoStack.pop();      // last in, first out
        last.reverse.run();
        return "Undone: " + last.description;
    }

    /** Undo history belongs to one login session. */
    public void clearUndoHistory() {
        undoStack.clear();
    }

    // ================= Permissions =================

    public boolean canManage(User actor, String clubId) {
        if (actor.getRole() == Role.ADMIN) {
            return true;
        }
        Club club = clubs.find(clubId);
        return actor.getRole() == Role.COORDINATOR && club != null
                && club.getCoordinatorId().equals(actor.getId());
    }

    private void requireManager(User actor, String clubId) throws InvalidOperationException {
        if (!canManage(actor, clubId)) {
            throw new InvalidOperationException("You can only manage your own club");
        }
    }

    private void requireAdmin(User actor) throws InvalidOperationException {
        if (actor.getRole() != Role.ADMIN) {
            throw new InvalidOperationException("Administrator access needed");
        }
    }
}
