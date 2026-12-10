package gui;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.Window;
import java.util.ArrayList;
import java.util.List;

import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;

import exceptions.EventFullException;
import models.Event;
import models.Registration;
import models.Student;
import models.User;
import services.CampusService;

/** Screen 8: participant management (who is registered, who is waiting). */
public class ParticipantsPage extends Page {
    private static final long serialVersionUID = 1L;

    /** Everything one event's participant lists need, gathered on the background thread. */
    private static final class Snapshot {
        List<Object[]> seated = new ArrayList<>();
        List<Object[]> waiting = new ArrayList<>();
        String summary = "";
    }

    private final JComboBox<Fmt.Option> eventBox = new JComboBox<>();
    private final JLabel summary = Theme.label(" ", Font.PLAIN, 13f, Theme.MUTED);
    private final DataTable seated = new DataTable("ID", "Name", "Email", "Year / Section", "Status");
    private final DataTable waiting = new DataTable("Position", "ID", "Name", "Email");
    private final ModernButton register = new ModernButton("Register a student",
            ModernButton.Kind.PRIMARY);
    private final ModernButton remove = new ModernButton("Remove participant",
            ModernButton.Kind.DANGER);
    private final ModernButton removeWaiting = new ModernButton("Remove from waiting list");
    private String wantedEventId;
    private boolean loading;

    public ParticipantsPage(AppContext ctx, AppShell shell) {
        super(ctx, shell);
        eventBox.setFont(Theme.font(Font.PLAIN, 13f));
        eventBox.setPreferredSize(new Dimension(430, 36));

        JPanel top = new JPanel(new BorderLayout(12, 0));
        top.setOpaque(false);
        top.setBorder(javax.swing.BorderFactory.createEmptyBorder(0, 0, 10, 0));
        JPanel pick = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 8, 0));
        pick.setOpaque(false);
        pick.add(Theme.label("Event", Font.BOLD, 12.5f, Theme.MUTED));
        pick.add(eventBox);
        top.add(pick, BorderLayout.WEST);
        top.add(summary, BorderLayout.CENTER);
        add(top, BorderLayout.NORTH);

        seated.setHeading("Registered students", null, null);
        seated.widths(66, 170, 210, 120, 112);
        seated.setEmptyText("Nobody has registered for this event yet");
        seated.addAction(register);
        seated.addAction(remove);
        waiting.setHeading("Waiting list (first come, first served)", null, null);
        waiting.hideSearch();
        waiting.widths(80, 66, 170, 210);
        waiting.setEmptyText("The waiting list is empty");
        waiting.addAction(removeWaiting);

        JPanel both = new JPanel(new GridLayout(2, 1, 0, 14));
        both.setOpaque(false);
        both.add(seated);
        both.add(waiting);
        add(both, BorderLayout.CENTER);

        eventBox.addActionListener(e -> {
            if (!loading) {
                loadSnapshot();
            }
        });
        register.addActionListener(e -> registerStudent());
        remove.addActionListener(e -> removeSelected(seated, 0, "participant"));
        removeWaiting.addActionListener(e -> removeSelected(waiting, 1, "waiting-list entry"));
        seated.onSelectionChanged(this::updateButtons);
        waiting.onSelectionChanged(this::updateButtons);
        updateButtons();
    }

    @Override
    public String title() {
        return "Participant Management";
    }

    @Override
    public String subtitle() {
        return "See who is registered, add students by hand or remove them";
    }

    @Override
    public void onNavigate(Object argument) {
        wantedEventId = String.valueOf(argument);
    }

    private String selectedEventId() {
        Fmt.Option option = (Fmt.Option) eventBox.getSelectedItem();
        return option == null ? null : option.id;
    }

    private void updateButtons() {
        boolean haveEvent = selectedEventId() != null;
        register.setEnabled(haveEvent);
        remove.setEnabled(seated.selected() != null);
        removeWaiting.setEnabled(waiting.selected() != null);
    }

    @Override
    public void refresh() {
        String keep = wantedEventId != null ? wantedEventId : selectedEventId();
        wantedEventId = null;
        read(() -> {
            List<Fmt.Option> options = new ArrayList<>();
            for (Event event : service().eventsManagedBy(user())) {
                options.add(new Fmt.Option(event.getId(), event.getId() + " - " + event.getName()
                        + " (" + event.getDate() + ")"));
            }
            return options;
        }, options -> {
            loading = true;
            eventBox.removeAllItems();
            Fmt.Option select = null;
            for (Fmt.Option option : options) {
                eventBox.addItem(option);
                if (option.id.equals(keep)) {
                    select = option;
                }
            }
            if (select != null) {
                eventBox.setSelectedItem(select);
            }
            loading = false;
            loadSnapshot();
        });
    }

    private void loadSnapshot() {
        String eventId = selectedEventId();
        updateButtons();
        if (eventId == null) {
            seated.setRows(new ArrayList<>());
            waiting.setRows(new ArrayList<>());
            summary.setText("There are no events to show yet.");
            return;
        }
        read(() -> snapshotOf(service(), eventId), snap -> {
            seated.setRows(snap.seated);
            waiting.setRows(snap.waiting);
            summary.setText(snap.summary);
        });
    }

    private static Snapshot snapshotOf(CampusService s, String eventId) throws Exception {
        Snapshot snap = new Snapshot();
        Event event = s.findEvent(eventId);
        for (String studentId : event.getParticipantIds()) {
            User u = s.findUser(studentId);
            Registration r = s.findRegistration(studentId, eventId);
            String yearSection = u instanceof Student
                    ? "Year " + ((Student) u).getYear() + " / " + ((Student) u).getSection() : "-";
            snap.seated.add(new Object[] {studentId, u == null ? "-" : u.getName(),
                u == null ? "-" : u.getEmail(), yearSection,
                r == null ? "REGISTERED" : r.getStatus().name()});
        }
        int position = 1;
        for (String studentId : event.getWaitlistIds()) {
            User u = s.findUser(studentId);
            snap.waiting.add(new Object[] {position++, studentId, u == null ? "-" : u.getName(),
                u == null ? "-" : u.getEmail()});
        }
        snap.summary = event.getRegisteredCount() + " of " + event.getCapacity() + " seats taken, "
                + snap.waiting.size() + " waiting. " + (event.isPast() ? "This event is over." : "");
        return snap;
    }

    // ----- actions -----

    private void registerStudent() {
        String eventId = selectedEventId();
        if (eventId == null) {
            return;
        }
        read(() -> {
            // students who neither hold a seat nor wait yet
            Event event = service().findEvent(eventId);
            List<String> taken = new ArrayList<>(event.getParticipantIds());
            taken.addAll(event.getWaitlistIds());
            List<Fmt.Option> options = new ArrayList<>();
            for (Student student : service().students()) {
                if (!taken.contains(student.getId())) {
                    options.add(new Fmt.Option(student.getId(),
                            student.getId() + " - " + student.getName()));
                }
            }
            return options;
        }, options -> {
            if (options.isEmpty()) {
                Messages.info(this, "Nobody to add", "Every student is already registered or waiting.");
                return;
            }
            new AddDialog(window(), eventId, options).setVisible(true);
        });
    }

    private void removeSelected(DataTable source, int idColumn, String what) {
        Object[] row = source.selected();
        String eventId = selectedEventId();
        if (row == null || eventId == null) {
            return;
        }
        String studentId = String.valueOf(row[idColumn]);
        if (!Messages.confirm(this, "Remove " + what, "Remove " + studentId + " from this event?\n"
                + "If the next student is waiting, they get the seat automatically.")) {
            return;
        }
        write(() -> {
            // cancelRegistration also leaves the waiting list and promotes the next student
            service().cancelRegistration(service().findStudent(studentId), eventId);
            return null;
        }, v -> {
            ok(studentId + " removed");
            loadSnapshot();
        });
    }

    /** Lets a manager register a student; offers the waiting list if the event is full. */
    private final class AddDialog extends FormDialog {
        private static final long serialVersionUID = 1L;
        private final String eventId;
        private final JComboBox<Fmt.Option> students;

        AddDialog(Window owner, String eventId, List<Fmt.Option> options) {
            super(owner, ParticipantsPage.this.ctx, "Register a student",
                    "The seat limit and duplicate check apply exactly as they do for students.",
                    "Register");
            this.eventId = eventId;
            students = combo(options.toArray(new Fmt.Option[0]));
            addField("Student", students);
            finish();
        }

        @Override
        protected void submit() {
            String studentId = ((Fmt.Option) students.getSelectedItem()).id;
            busy(true);
            // the overload that takes IDs: register(String, String)
            Async.write(ctx, this, () -> service().register(studentId, eventId), message -> {
                dispose();
                ok(message);
                loadSnapshot();
            }, error -> {
                busy(false);
                if (error instanceof EventFullException && Messages.confirm(this, "Event is full",
                        error.getMessage() + "\n\nPut " + studentId + " on the waiting list instead?")) {
                    Async.write(ctx, this, () -> service().joinWaitlist(
                            service().findStudent(studentId), service().findEvent(eventId)),
                            position -> {
                                dispose();
                                ok(studentId + " is on the waiting list at position " + position);
                                loadSnapshot();
                            }, this::fail);
                } else {
                    fail(error);
                }
            });
        }
    }
}
