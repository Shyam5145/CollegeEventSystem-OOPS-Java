package gui;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Window;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import javax.swing.ButtonGroup;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JToggleButton;

import exceptions.EventFullException;
import models.Event;
import models.EventCategory;
import models.Registration;
import models.RegistrationStatus;
import models.Student;

/**
 * Screen 7: event registration, for students. "Browse events" uses CampusService.search();
 * "My registrations" lets the student cancel or rate.
 */
public class EventRegistrationPage extends Page {
    private static final long serialVersionUID = 1L;

    private final CardLayout cards = new CardLayout();
    private final JPanel body = new JPanel(cards);
    private final ModernButton browseTab = new ModernButton("Browse events", ModernButton.Kind.PRIMARY);
    private final ModernButton mineTab = new ModernButton("My registrations", ModernButton.Kind.GHOST);

    // browse tab
    private final DataTable browse = new DataTable("ID", "Event", "Club", "Category", "Date",
            "Venue", "Fee", "Seats", "You");
    private final JComboBox<String> categoryBox;
    private final ModernButton register = new ModernButton("Register", ModernButton.Kind.PRIMARY);
    private final JLabel detail = Theme.label("Select an event to see its details.", Font.PLAIN, 13f,
            Theme.MUTED);

    // my registrations tab
    private final DataTable mine = new DataTable("ID", "Event", "Date", "Venue", "Fee", "Status");
    private final ModernButton cancel = new ModernButton("Cancel registration", ModernButton.Kind.DANGER);
    private final ModernButton rate = new ModernButton("Rate event");

    public EventRegistrationPage(AppContext ctx, AppShell shell) {
        super(ctx, shell);

        // ----- browse -----
        browse.widths(66, 160, 110, 88, 100, 110, 68, 140, 90);
        browse.setEmptyText("No upcoming events match your search");
        browse.setLocalSearch(false);                       // the backend does the searching
        categoryBox = browse.addFilter("Category", -1, Fmt.categoryOptions());
        browse.onQueryChange(this::loadBrowse);
        browse.addAction(register);
        register.addActionListener(e -> register());
        browse.onDoubleClick(this::register);
        browse.onSelectionChanged(() -> {
            Object[] row = browse.selected();
            register.setEnabled(row != null && "-".equals(String.valueOf(row[8])));
            detail.setText(row == null ? "Select an event to see its details."
                    : String.valueOf(row[9]));
        });
        register.setEnabled(false);
        JPanel browsePanel = new JPanel(new BorderLayout(0, 10));
        browsePanel.setOpaque(false);
        browsePanel.add(browse, BorderLayout.CENTER);
        Card detailCard = new Card(new BorderLayout());
        detailCard.add(detail, BorderLayout.CENTER);
        detailCard.setBorder(javax.swing.BorderFactory.createEmptyBorder(12, 18, 12, 18));
        detailCard.setPreferredSize(new Dimension(100, 48));
        browsePanel.add(detailCard, BorderLayout.SOUTH);

        // ----- my registrations -----
        mine.widths(66, 190, 100, 130, 70, 112);
        mine.setEmptyText("You have not registered for any event yet");
        mine.addFilter("Status", 5, "All", "Registered", "Waitlisted", "Attended", "Absent",
                "Cancelled");
        mine.addAction(cancel);
        mine.addAction(rate);
        cancel.addActionListener(e -> cancelRegistration());
        rate.addActionListener(e -> rateEvent());
        mine.onSelectionChanged(this::updateMineButtons);
        updateMineButtons();

        body.setOpaque(false);
        body.add(browsePanel, "browse");
        body.add(mine, "mine");

        JPanel tabs = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 6, 0));
        tabs.setOpaque(false);
        tabs.setBorder(javax.swing.BorderFactory.createEmptyBorder(0, 0, 10, 0));
        tabs.add(browseTab);
        tabs.add(mineTab);
        browseTab.addActionListener(e -> showTab(true));
        mineTab.addActionListener(e -> showTab(false));
        add(tabs, BorderLayout.NORTH);
        add(body, BorderLayout.CENTER);
    }

    @Override
    public String title() {
        return "Events & Registration";
    }

    @Override
    public String subtitle() {
        return "Find an event, take a seat, or join the waiting list when it is full";
    }

    private void showTab(boolean browseSelected) {
        cards.show(body, browseSelected ? "browse" : "mine");
        browseTab.setKind(browseSelected ? ModernButton.Kind.PRIMARY : ModernButton.Kind.GHOST);
        mineTab.setKind(browseSelected ? ModernButton.Kind.GHOST : ModernButton.Kind.PRIMARY);
        refresh();
    }

    @Override
    public void refresh() {
        loadBrowse();
        loadMine();
    }

    @Override
    public void onNavigate(Object argument) {
        showTab(true);
    }

    // ----- loading -----

    private void loadBrowse() {
        String keyword = browse.query();
        int chosen = categoryBox.getSelectedIndex();
        EventCategory category = chosen <= 0 ? null : EventCategory.values()[chosen - 1];
        Student me = (Student) user();
        read(() -> {
            Map<String, String> clubs = Fmt.clubNames(service());
            List<Object[]> rows = new ArrayList<>();
            for (Event event : service().search(keyword, category)) {       // backend search
                Registration mineRegistration = service().findRegistration(me.getId(), event.getId());
                String you = mineRegistration == null
                        || mineRegistration.getStatus() == RegistrationStatus.CANCELLED
                        ? "-" : mineRegistration.getStatus().name();
                String club = clubs.getOrDefault(event.getClubId(), "-");
                rows.add(new Object[] {event.getId(), event.getName(), club,
                    event.getCategory().getLabel(), event.getDate(), event.getVenue(),
                    new Fmt.Money(event.getFee()),
                    new Fmt.Seats(event.getRegisteredCount(), event.getCapacity()), you,
                    event.describe()});
            }
            return rows;
        }, browse::setRows);
    }

    private void loadMine() {
        Student me = (Student) user();
        read(() -> {
            List<Object[]> rows = new ArrayList<>();
            for (Registration r : service().registrationsOf(me.getId())) {
                Event event = service().findEvent(r.getEventId());
                rows.add(new Object[] {event.getId(), event.getName(), event.getDate(),
                    event.getVenue(), new Fmt.Money(event.getFee()), r.getStatus().name()});
            }
            return rows;
        }, mine::setRows);
    }

    private void updateMineButtons() {
        Object[] row = mine.selected();
        String status = row == null ? "" : String.valueOf(row[5]);
        cancel.setEnabled(status.equals("REGISTERED") || status.equals("WAITLISTED"));
        rate.setEnabled(status.equals("ATTENDED"));
    }

    // ----- actions -----

    private void register() {
        Object[] row = browse.selected();
        if (row == null || !"-".equals(String.valueOf(row[8]))) {
            return;
        }
        String eventId = String.valueOf(row[0]);
        String eventName = String.valueOf(row[1]);
        Student me = (Student) user();
        Async.write(ctx, this, () -> service().register(me, service().findEvent(eventId)),
                message -> {
                    ok(message);
                    refresh();
                }, error -> {
                    if (error instanceof EventFullException) {
                        offerWaitlist(eventId, eventName, error.getMessage());
                    } else {
                        Messages.error(this, error);      // duplicates, past events, ...
                        refresh();
                    }
                });
    }

    /** The console asked "Join the waiting list?" when the event was full; so do we. */
    private void offerWaitlist(String eventId, String eventName, String reason) {
        if (!Messages.confirm(this, "Event is full", reason
                + "\n\nWould you like to join the waiting list for \"" + eventName + "\"?\n"
                + "You will get a seat automatically if someone cancels.")) {
            refresh();
            return;
        }
        Student me = (Student) user();
        write(() -> service().joinWaitlist(me, service().findEvent(eventId)), position -> {
            ok("On the waiting list at position " + position);
            refresh();
        });
    }

    private void cancelRegistration() {
        Object[] row = mine.selected();
        if (row == null) {
            return;
        }
        String eventId = String.valueOf(row[0]);
        boolean waiting = "WAITLISTED".equals(String.valueOf(row[5]));
        if (!Messages.confirm(this, "Cancel registration", "Cancel your "
                + (waiting ? "waiting-list spot" : "registration") + " for \"" + row[1] + "\"?")) {
            return;
        }
        Student me = (Student) user();
        write(() -> {
            service().cancelRegistration(me, eventId);
            return null;
        }, v -> {
            ok("Registration cancelled");
            refresh();
        });
    }

    private void rateEvent() {
        Object[] row = mine.selected();
        if (row == null) {
            return;
        }
        new RatingDialog(window(), String.valueOf(row[0]), String.valueOf(row[1])).setVisible(true);
    }

    /** Five toggle buttons, 1 to 5 stars. */
    private final class RatingDialog extends FormDialog {
        private static final long serialVersionUID = 1L;
        private final String eventId;
        private final ButtonGroup group = new ButtonGroup();
        private int stars = 5;

        RatingDialog(Window owner, String eventId, String eventName) {
            super(owner, EventRegistrationPage.this.ctx, "Rate event",
                    "How was \"" + eventName + "\"? You can rate each event once.", "Submit rating");
            this.eventId = eventId;
            JPanel row = new JPanel(new java.awt.GridLayout(1, 5, 8, 0));
            row.setOpaque(false);
            for (int i = 1; i <= 5; i++) {
                final int value = i;
                JToggleButton star = new JToggleButton(String.valueOf(i));
                star.setFont(Theme.font(Font.BOLD, 15f));
                star.setPreferredSize(new Dimension(54, 46));
                star.setFocusPainted(false);
                star.setSelected(i == 5);
                star.addActionListener(e -> stars = value);
                group.add(star);
                row.add(star);
            }
            addField("Stars (1 = poor, 5 = excellent)", row);
            finish();
        }

        @Override
        protected void submit() {
            Student me = (Student) user();
            busy(true);
            Async.write(ctx, this, () -> {
                service().rateEvent(me, eventId, stars);
                return null;
            }, v -> {
                dispose();
                ok("Thanks for the feedback");
                refresh();
            }, this::fail);
        }
    }
}
