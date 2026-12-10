package services;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import exceptions.AppException;
import exceptions.DataFileException;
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
import utilities.FileStore;
import utilities.StringUtils;

/** Converts objects to text lines and back. */
public class DataManager {
    private final FileStore store;
    private final CampusService service;

    public DataManager(FileStore store, CampusService service) {
        this.store = store;
        this.service = service;
    }

    public void save() throws DataFileException {
        List<String> users = new ArrayList<>();
        List<String> notices = new ArrayList<>();
        for (User user : service.users) {
            Object year = "";
            Object section = "";
            if (user instanceof Student) {
                year = ((Student) user).getYear();
                section = ((Student) user).getSection();
            }
            users.add(StringUtils.encode(user.getRole(), user.getId(), user.getName(),
                    user.getEmail(), user.getPasswordHash(), year, section));
            for (String message : user.getInbox()) {
                notices.add(StringUtils.encode(user.getId(), message));
            }
        }
        List<String> clubs = new ArrayList<>();
        for (Club club : service.clubs) {
            clubs.add(StringUtils.encode(club.getId(), club.getName(), club.getDescription(),
                    club.getCoordinatorId(), club.getStatus(),
                    String.join(",", club.getSortedMemberIds())));
        }
        List<String> events = new ArrayList<>();
        for (Event event : service.events) {
            events.add(StringUtils.encode(event.getId(), event.getName(), event.getClubId(),
                    event.getCategory(), event.getDate(), event.getVenue(), event.getCapacity(),
                    event.getFee(), String.join(",", event.getWaitlistIds()),
                    String.join(",", event.getRatingEntries())));
        }
        List<String> registrations = new ArrayList<>();
        for (Registration r : service.registrations.values()) {
            registrations.add(StringUtils.encode(r.getStudentId(), r.getEventId(), r.getStatus()));
        }
        List<String> announcements = new ArrayList<>();
        for (Announcement a : service.announcements) {
            announcements.add(StringUtils.encode(a.getClubId(), a.getDate(), a.getMessage()));
        }
        store.writeLines("users.txt", users);
        store.writeLines("clubs.txt", clubs);
        store.writeLines("events.txt", events);
        store.writeLines("registrations.txt", registrations);
        store.writeLines("announcements.txt", announcements);
        store.writeLines("notices.txt", notices);
    }

    /** Loads saved data, or creates sample data on the very first run. */
    public void load() throws AppException {
        if (!store.exists("users.txt")) {
            seed();
            save();
            return;
        }
        String file = "users.txt";
        try {
            for (String line : store.readLines(file)) {
                loadUser(StringUtils.decode(line));
            }
            file = "clubs.txt";
            for (String line : store.readLines(file)) {
                String[] f = StringUtils.decode(line);
                Club club = new Club(f[0], f[1], f[2], f[3], ClubStatus.valueOf(f[4]));
                for (String member : split(f[5])) {
                    club.addMember(member);
                }
                service.clubs.add(club);
            }
            file = "events.txt";
            for (String line : store.readLines(file)) {
                loadEvent(StringUtils.decode(line));
            }
            file = "registrations.txt";
            for (String line : store.readLines(file)) {
                String[] f = StringUtils.decode(line);
                Registration r = new Registration(f[0], f[1], RegistrationStatus.valueOf(f[2]));
                service.putRegistration(r);
                if (r.getStatus().holdsSeat()) {
                    service.findEvent(r.getEventId()).restoreSeat(r.getStudentId());
                }
            }
            file = "announcements.txt";
            for (String line : store.readLines(file)) {
                String[] f = StringUtils.decode(line);
                service.announcements.add(new Announcement(f[0], LocalDate.parse(f[1]), f[2]));
            }
            file = "notices.txt";
            List<String> notices = store.readLines(file);
            for (int i = notices.size() - 1; i >= 0; i--) {   // receive() adds at the front
                String[] f = StringUtils.decode(notices.get(i));
                service.users.find(f[0]).receive(f[1]);
            }
        } catch (RuntimeException e) {
            // stop here: continuing and saving would overwrite the records we could not read
            throw new DataFileException("Damaged data in " + file + " (" + e + ")", e);
        }
    }

    private void loadUser(String[] f) {
        Role role = Role.valueOf(f[0]);
        switch (role) {
            case ADMIN:
                service.users.add(new Administrator(f[1], f[2], f[3], f[4]));
                break;
            case COORDINATOR:
                service.users.add(new ClubCoordinator(f[1], f[2], f[3], f[4]));
                break;
            default:
                service.users.add(new Student(f[1], f[2], f[3], f[4],
                        Integer.parseInt(f[5]), f[6].charAt(0)));
        }
    }

    private void loadEvent(String[] f) throws AppException {
        Event event = new Event(f[0], f[1], f[2], EventCategory.valueOf(f[3]),
                LocalDate.parse(f[4]), f[5], Integer.parseInt(f[6]), Double.parseDouble(f[7]));
        for (String waiting : split(f[8])) {
            event.joinWaitlist(waiting);
        }
        for (String entry : split(f[9])) {
            int colon = entry.indexOf(':');
            event.addRating(entry.substring(0, colon), Integer.parseInt(entry.substring(colon + 1)));
        }
        service.events.add(event);
    }

    private static String[] split(String list) {
        return list.isEmpty() ? new String[0] : list.split(",");
    }

    private void seed() throws AppException {
        Administrator admin = new Administrator("A001", "College Admin", "admin@college.edu",
                StringUtils.hashPassword("A001", "admin123"));
        service.users.add(admin);
        ClubCoordinator ravi = service.addCoordinator(admin, "Ravi Kumar", "ravi@college.edu", "coord123");
        ClubCoordinator meena = service.addCoordinator(admin, "Meena Iyer", "meena@college.edu", "coord123");
        Student asha = service.registerStudent("Asha Rao", "asha@college.edu", "stud123", 2, 'A');
        Student john = service.registerStudent("John Mathew", "john@college.edu", "stud123", 2, 'B');

        Club coding = service.createClub(admin, "Coding Club",
                "Weekly programming contests and peer learning", ravi.getId());
        Club cultural = service.createClub(admin, "Cultural Club",
                "Music, dance and theatre", meena.getId());
        service.createClub(meena, "Photography Club", "Photo walks and exhibitions", meena.getId());
        coding.addMember(asha.getId());
        cultural.addMember(john.getId());

        LocalDate today = LocalDate.now();
        service.createEvent(admin, coding.getId(), "Code Sprint", EventCategory.TECHNICAL,
                today.plusDays(10), "Lab 3", 2);
        service.createEvent(admin, coding.getId(), "Git Workshop", EventCategory.WORKSHOP,
                today.plusDays(15), "Seminar Hall", 40, 100.0);
        service.createEvent(admin, cultural.getId(), "Annual Fest", EventCategory.CULTURAL,
                today.plusDays(30), "Open Air Theatre", 300);
        service.createEvent(admin, Announcement.COLLEGE, "Sports Day", EventCategory.SPORTS,
                today.plusDays(20), "Main Ground", 200);

        // one finished event, so attendance and ratings can be shown straight away
        Event past = new Event(service.events.nextId('E'), "Orientation Quiz", coding.getId(),
                EventCategory.TECHNICAL, today.minusDays(7), "Room 101", 50, 0);
        service.events.add(past);
        past.restoreSeat(asha.getId());
        service.putRegistration(new Registration(asha.getId(), past.getId(),
                RegistrationStatus.ATTENDED));

        service.announce(admin, Announcement.COLLEGE, "welcome to the new semester");
        service.clearUndoHistory();
        service.flushNotifications();
    }
}
