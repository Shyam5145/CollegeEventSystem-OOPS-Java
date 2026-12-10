package gui;

import java.util.ArrayList;
import java.util.List;

import models.Club;
import models.ClubStatus;
import models.Event;

import services.CampusService;

/** Screen 4: the club coordinator's overview of their own clubs and events. */
public class CoordinatorDashboardPage extends DashboardPage {
    private static final long serialVersionUID = 1L;

    public CoordinatorDashboardPage(AppContext ctx, AppShell shell) {
        super(ctx, shell);
    }

    @Override
    public String title() {
        return "Coordinator Dashboard";
    }

    @Override
    public String subtitle() {
        return "Your clubs, members and upcoming events";
    }

    @Override
    protected void load(Data data) {
        CampusService s = service();
        int approved = 0;
        int pending = 0;
        int members = 0;
        List<Object[]> clubRows = new ArrayList<>();
        for (Club club : s.clubsByName().values()) {
            if (!s.canManage(user(), club.getId())) {
                continue;
            }
            if (club.getStatus() == ClubStatus.APPROVED) {
                approved++;
            } else if (club.getStatus() == ClubStatus.PENDING) {
                pending++;
            }
            members += membersOf(club);
            clubRows.add(new Object[] {club.getId(), club.getName(), membersOf(club),
                club.getStatus().name()});
        }
        List<Object[]> eventRows = new ArrayList<>();
        int upcoming = 0;
        int booked = 0;
        for (Event event : s.eventsManagedBy(user())) {
            booked += event.getRegisteredCount();
            if (upcoming(event)) {
                upcoming++;
                if (eventRows.size() < 6) {
                    eventRows.add(new Object[] {event.getId(), event.getName(), event.getDate(),
                        new Fmt.Seats(event.getRegisteredCount(), event.getCapacity())});
                }
            }
        }
        data.tile("My clubs", approved, pending + " waiting for approval", Theme.PRIMARY);
        data.tile("Members", members, "across your clubs", Theme.INFO);
        data.tile("Upcoming events", upcoming, "you are running", Theme.WARNING);
        data.tile("Seats booked", booked, "across your events", Theme.SUCCESS);

        data.blocks.add(new Block("My upcoming events", "events",
                new String[] {"ID", "Event", "Date", "Seats"}, eventRows,
                new int[] {66, 160, 100, 150}, 3));
        data.blocks.add(new Block("My clubs", "clubs",
                new String[] {"ID", "Club", "Members", "Status"}, clubRows,
                new int[] {66, 140, 70, 100}, 2));
        data.feed.addAll(latest(s, a -> s.canManage(user(), a.getClubId()), 4));
        data.feedTitle = "Announcements you sent";
    }
}
