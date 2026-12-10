package gui;

import java.awt.BorderLayout;
import java.awt.Window;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import javax.swing.JComboBox;
import javax.swing.JSpinner;
import javax.swing.JTextField;

import models.Announcement;
import models.Club;
import models.ClubStatus;
import models.Event;
import models.EventCategory;
import models.Role;

/** Screen 6: event management for administrators and coordinators. */
public class EventsPage extends Page {
    private static final long serialVersionUID = 1L;

    private final DataTable table = new DataTable(Fmt.EVENT_COLUMNS);
    private final ModernButton create = new ModernButton("Create event", ModernButton.Kind.PRIMARY);
    private final ModernButton edit = new ModernButton("Edit event");
    private final ModernButton delete = new ModernButton("Delete", ModernButton.Kind.DANGER);
    private final ModernButton participants = new ModernButton("Participants");

    public EventsPage(AppContext ctx, AppShell shell) {
        super(ctx, shell);
        table.widths(66, 160, 110, 88, 100, 110, 68, 140, 90, 112);
        table.setEmptyText("No events yet. Create the first one.");
        table.addFilter("Category", 3, Fmt.categoryOptions());
        table.addFilter("Status", 9, "All", "Open", "Today", "Full", "Completed");
        table.addAction(create);
        table.addAction(edit);
        table.addAction(delete);
        table.addAction(participants);
        add(table, BorderLayout.CENTER);

        create.addActionListener(e -> createEvent());
        edit.addActionListener(e -> editEvent());
        delete.addActionListener(e -> deleteEvent());
        participants.addActionListener(e -> {
            Object[] row = table.selected();
            if (row != null) {
                shell.navigate("participants", String.valueOf(row[0]));
            }
        });
        table.onDoubleClick(this::editEvent);
        table.onSelectionChanged(() -> {
            boolean any = table.selected() != null;
            edit.setEnabled(any);
            delete.setEnabled(any);
            participants.setEnabled(any);
        });
        edit.setEnabled(false);
        delete.setEnabled(false);
        participants.setEnabled(false);
    }

    @Override
    public String title() {
        return "Event Management";
    }

    @Override
    public String subtitle() {
        return user().getRole() == Role.ADMIN ? "All events in the college"
                : "Events of the clubs you coordinate";
    }

    @Override
    public void refresh() {
        read(() -> {
            Map<String, String> clubs = Fmt.clubNames(service());
            List<Object[]> rows = new ArrayList<>();
            for (Event event : service().eventsManagedBy(user())) {       // sorted by date
                rows.add(Fmt.eventRow(event, clubs));
            }
            return rows;
        }, table::setRows);
    }

    // ----- actions -----

    private void createEvent() {
        read(() -> {
            List<Fmt.Option> options = new ArrayList<>();
            if (user().getRole() == Role.ADMIN) {
                options.add(new Fmt.Option(Announcement.COLLEGE, "College-wide event"));
            }
            for (Club club : service().clubsByName().values()) {
                if (club.getStatus() == ClubStatus.APPROVED && service().canManage(user(), club.getId())) {
                    options.add(new Fmt.Option(club.getId(), club.getName()));
                }
            }
            return options;
        }, options -> {
            if (options.isEmpty()) {
                Messages.warn(this, "No approved club",
                        "You need an approved club before you can create events.");
                return;
            }
            new EventDialog(window(), null, options).setVisible(true);
        });
    }

    private void editEvent() {
        Object[] row = table.selected();
        if (row != null) {
            new EventDialog(window(), row, null).setVisible(true);
        }
    }

    private void deleteEvent() {
        Object[] row = table.selected();
        if (row == null) {
            return;
        }
        String id = String.valueOf(row[0]);
        if (!Messages.confirm(this, "Delete event", "Delete \"" + row[1] + "\"?\n\n"
                + "Registered students are notified and their registrations are removed."
                + (user().getRole() == Role.ADMIN ? "\nUse \"Undo last action\" to bring it back." : ""))) {
            return;
        }
        write(() -> {
            service().deleteEvent(user(), id);
            return null;
        }, v -> {
            ok("Event deleted");
            refresh();
        });
    }

    // ----- create / edit form -----

    /** Create (row == null) or edit (row = selected table row). */
    private final class EventDialog extends FormDialog {
        private static final long serialVersionUID = 1L;
        private final Object[] existing;
        private final JComboBox<Fmt.Option> club;
        private final JTextField name;
        private final JComboBox<EventCategory> category;
        private final JSpinner date;
        private final JTextField venue;
        private final JSpinner capacity;
        private final JTextField fee;

        EventDialog(Window owner, Object[] existing, List<Fmt.Option> clubs) {
            super(owner, EventsPage.this.ctx, existing == null ? "Create event" : "Edit event",
                    existing == null ? "Fill in the details. Students can register as soon as it is saved."
                            : "Change the name, date, venue or number of seats. Registered students are told about date or venue changes.",
                    existing == null ? "Create event" : "Save changes");
            this.existing = existing;
            if (existing == null) {
                club = combo(clubs.toArray(new Fmt.Option[0]));
                addField("Club", club);
            } else {
                club = null;
            }
            name = textField(existing == null ? "" : String.valueOf(existing[1]));
            addField("Event name", name);
            if (existing == null) {
                category = combo(EventCategory.values());
                category.setRenderer(new javax.swing.DefaultListCellRenderer() {
                    private static final long serialVersionUID = 1L;

                    @Override
                    public java.awt.Component getListCellRendererComponent(javax.swing.JList<?> list,
                            Object value, int index, boolean selected, boolean focus) {
                        return super.getListCellRendererComponent(list,
                                ((EventCategory) value).getLabel(), index, selected, focus);
                    }
                });
                fee = textField("0");
                addPair("Category", category, "Fee in Rs. (0 = free)", fee);
            } else {
                category = null;
                fee = null;
            }
            LocalDate start = existing == null ? LocalDate.now().plusDays(7)
                    : (LocalDate) existing[4];
            date = dateSpinner(start);
            int seats = existing == null ? 50 : ((Fmt.Seats) existing[7]).capacity;
            capacity = numberSpinner(seats, 1, Event.MAX_CAPACITY);
            addPair("Date (yyyy-MM-dd)", date, "Seats (1-" + Event.MAX_CAPACITY + ")", capacity);
            venue = textField(existing == null ? "" : String.valueOf(existing[5]));
            addField("Venue", venue);
            finish();
        }

        @Override
        protected void submit() {
            String newName = text(name);
            String newVenue = text(venue);
            LocalDate newDate = dateOf(date);
            int seats = (Integer) capacity.getValue();
            if (!interfaces.Manageable.isValidName(newName)) {
                fail("Event name needs at least 3 characters.");
                return;
            }
            if (newVenue.isEmpty()) {
                fail("Please enter a venue.");
                return;
            }
            if (existing == null) {
                createNew(newName, newVenue, newDate, seats);
            } else {
                saveChanges(newName, newVenue, newDate, seats);
            }
        }

        private void createNew(String newName, String newVenue, LocalDate newDate, int seats) {
            if (newDate.isBefore(LocalDate.now())) {
                fail("The date cannot be in the past.");
                return;
            }
            double amount;
            try {
                amount = Double.parseDouble(text(fee));
            } catch (NumberFormatException e) {                   // built-in exception
                fail("The fee must be a number, for example 0 or 150.");
                return;
            }
            if (amount < 0 || Double.isNaN(amount) || Double.isInfinite(amount)) {
                fail("The fee cannot be negative.");
                return;
            }
            String clubId = ((Fmt.Option) club.getSelectedItem()).id;
            EventCategory chosen = (EventCategory) category.getSelectedItem();
            busy(true);
            // the overloaded createEvent: with a fee, or without one for free events
            Async.write(ctx, this, () -> amount == 0
                    ? service().createEvent(user(), clubId, newName, chosen, newDate, newVenue, seats)
                    : service().createEvent(user(), clubId, newName, chosen, newDate, newVenue, seats,
                            amount), event -> {
                dispose();
                ok("Event " + event.getId() + " created");
                refresh();
            }, this::fail);
        }

        private void saveChanges(String newName, String newVenue, LocalDate newDate, int seats) {
            String id = String.valueOf(existing[0]);
            boolean nameChanged = !newName.equals(String.valueOf(existing[1]));
            boolean venueChanged = !newVenue.equals(String.valueOf(existing[5]));
            boolean dateChanged = !newDate.equals(existing[4]);
            boolean seatsChanged = seats != ((Fmt.Seats) existing[7]).capacity;
            if (!nameChanged && !venueChanged && !dateChanged && !seatsChanged) {
                dispose();
                return;
            }
            busy(true);
            Async.write(ctx, this, () -> {
                if (nameChanged || venueChanged || dateChanged) {
                    // blank text / null date means "keep the old value" in updateEvent
                    service().updateEvent(user(), id, nameChanged ? newName : "",
                            dateChanged ? newDate : null, venueChanged ? newVenue : "");
                }
                if (seatsChanged) {
                    service().changeCapacity(user(), id, seats);
                }
                return null;
            }, v -> {
                dispose();
                ok("Event updated");
                refresh();
            }, this::fail);
        }
    }
}
