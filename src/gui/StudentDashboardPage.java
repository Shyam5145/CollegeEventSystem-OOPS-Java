package gui;

import java.util.ArrayList;
import java.util.List;

import models.Club;
import models.ClubStatus;
import models.Event;
import models.Registration;
import models.RegistrationStatus;
import models.Student;
import services.CampusService;

/** Screen 3: the student's overview. */
public class StudentDashboardPage extends DashboardPage {
    private static final long serialVersionUID = 1L;

    public StudentDashboardPage(AppContext ctx, AppShell shell) {
        super(ctx, shell);
    }

    @Override
    public String title() {
        return "My Dashboard";
    }

    @Override
    public String subtitle() {
        return "Welcome back, " + user().getName() + ". Here is what is happening on campus.";
    }

    @Override
    protected void load(Data data) throws Exception {
        CampusService s = service();
        Student student = (Student) user();
        int joined = 0;
        for (Club club : s.clubsByName().values()) {
            if (club.getStatus() == ClubStatus.APPROVED && club.hasMember(student.getId())) {
                joined++;
            }
        }
        int seats = 0;
        int waiting = 0;
        int attended = 0;
        List<Object[]> myRows = new ArrayList<>();
        for (Registration r : s.registrationsOf(student.getId())) {
            if (r.getStatus() == RegistrationStatus.CANCELLED) {
                continue;
            }
            Event event = s.findEvent(r.getEventId());
            if (r.getStatus() == RegistrationStatus.WAITLISTED) {
                waiting++;
            } else if (r.getStatus() == RegistrationStatus.ATTENDED) {
                attended++;
            } else if (r.getStatus().holdsSeat() && !event.isPast()) {
                seats++;
            }
            if (myRows.size() < 6) {
                myRows.add(new Object[] {event.getId(), event.getName(), event.getDate(),
                    r.getStatus().name()});
            }
        }
        data.tile("Clubs joined", joined, "approved clubs", Theme.PRIMARY);
        data.tile("Upcoming seats", seats, "events you registered for", Theme.SUCCESS);
        data.tile("Waiting list", waiting, "waiting for a seat", Theme.WARNING);
        data.tile("Attended", attended, "events completed", Theme.INFO);

        List<Object[]> upcomingRows = new ArrayList<>();
        for (Event event : s.upcomingEvents()) {
            if (upcomingRows.size() == 6) {
                break;
            }
            Registration mine = s.findRegistration(student.getId(), event.getId());
            String you = mine == null || mine.getStatus() == RegistrationStatus.CANCELLED
                    ? "-" : mine.getStatus().name();
            upcomingRows.add(new Object[] {event.getId(), event.getName(), event.getDate(),
                new Fmt.Seats(event.getRegisteredCount(), event.getCapacity()), you});
        }
        data.blocks.add(new Block("Upcoming events", "events",
                new String[] {"ID", "Event", "Date", "Seats", "You"}, upcomingRows,
                new int[] {66, 130, 100, 140, 110}, 3));
        data.blocks.add(new Block("My registrations", "events",
                new String[] {"ID", "Event", "Date", "Status"}, myRows,
                new int[] {66, 120, 100, 112}, 2));
        for (String line : s.announcementsFor(student)) {
            if (data.feed.size() == 4) {
                break;
            }
            data.feed.add(FeedPanel.parseAnnouncement(line));
        }
    }
}
