package gui;

import java.util.ArrayList;
import java.util.List;

import models.Club;
import models.ClubStatus;
import models.Event;
import models.User;
import services.CampusService;

/** Screen 2: the administrator's overview. */
public class AdminDashboardPage extends DashboardPage {
    private static final long serialVersionUID = 1L;

    public AdminDashboardPage(AppContext ctx, AppShell shell) {
        super(ctx, shell);
    }

    @Override
    public String title() {
        return "Admin Dashboard";
    }

    @Override
    public String subtitle() {
        return "College-wide overview of students, clubs and events";
    }

    @Override
    protected void load(Data data) {
        CampusService s = service();
        int approved = 0;
        int pending = 0;
        List<Object[]> pendingRows = new ArrayList<>();
        for (Club club : s.clubsByName().values()) {
            if (club.getStatus() == ClubStatus.APPROVED) {
                approved++;
            } else if (club.getStatus() == ClubStatus.PENDING) {
                pending++;
                User owner = s.findUser(club.getCoordinatorId());
                pendingRows.add(new Object[] {club.getId(), club.getName(),
                    owner == null ? "-" : owner.getName(), club.getStatus().name()});
            }
        }
        List<Event> upcoming = s.upcomingEvents();
        int booked = 0;
        for (Event event : s.eventsByDate()) {
            booked += event.getRegisteredCount();
        }
        data.tile("Students", s.students().size(), "registered accounts", Theme.PRIMARY);
        data.tile("Coordinators", s.coordinators().size(), "club coordinators", Theme.INFO);
        data.tile("Clubs", approved, pending + " waiting for approval", Theme.SUCCESS);
        data.tile("Upcoming events", upcoming.size(), "open for registration", Theme.WARNING);
        data.tile("Seats booked", booked, "across all events", new java.awt.Color(0x8E5BD9));

        List<Object[]> eventRows = new ArrayList<>();
        for (Event event : upcoming) {
            if (eventRows.size() == 6) {
                break;
            }
            eventRows.add(new Object[] {event.getId(), event.getName(), event.getDate(),
                new Fmt.Seats(event.getRegisteredCount(), event.getCapacity())});
        }
        data.blocks.add(new Block("Upcoming events", "events",
                new String[] {"ID", "Event", "Date", "Seats"}, eventRows,
                new int[] {66, 160, 100, 150}, 3));
        data.blocks.add(new Block("Club requests waiting for approval", "clubs",
                new String[] {"ID", "Club", "Coordinator", "Status"}, pendingRows,
                new int[] {66, 130, 110, 90}, 2));
        data.feed.addAll(latest(s, a -> true, 4));
    }
}
