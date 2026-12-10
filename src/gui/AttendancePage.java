package gui;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Font;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;

import models.Event;
import models.RegistrationStatus;
import models.User;

/** Screen 9: mark who attended an event that is happening today or has already happened. */
public class AttendancePage extends Page {
    private static final long serialVersionUID = 1L;

    private final JComboBox<Fmt.Option> eventBox = new JComboBox<>();
    private final JLabel summary = Theme.label(" ", Font.PLAIN, 13f, Theme.MUTED);
    private final DataTable table = new DataTable("ID", "Name", "Email", "Status");
    private final ModernButton present = new ModernButton("Mark present", ModernButton.Kind.SUCCESS);
    private final ModernButton absent = new ModernButton("Mark absent", ModernButton.Kind.DANGER);
    private final ModernButton allPresent = new ModernButton("Mark everyone present");
    private boolean loading;

    public AttendancePage(AppContext ctx, AppShell shell) {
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

        table.setMultiSelect(true);
        table.widths(66, 190, 230, 120);
        table.setEmptyText("Attendance opens on the day of an event");
        table.addFilter("Status", 3, "All", "Registered", "Attended", "Absent");
        table.addAction(present);
        table.addAction(absent);
        table.addAction(allPresent);
        add(table, BorderLayout.CENTER);

        eventBox.addActionListener(e -> {
            if (!loading) {
                loadRows();
            }
        });
        present.addActionListener(e -> mark(true, false));
        absent.addActionListener(e -> mark(false, false));
        allPresent.addActionListener(e -> mark(true, true));
        table.onSelectionChanged(this::updateButtons);
        updateButtons();
    }

    @Override
    public String title() {
        return "Attendance Management";
    }

    @Override
    public String subtitle() {
        return "Select students and mark them present or absent";
    }

    private String selectedEventId() {
        Fmt.Option option = (Fmt.Option) eventBox.getSelectedItem();
        return option == null ? null : option.id;
    }

    private void updateButtons() {
        boolean haveEvent = selectedEventId() != null;
        present.setEnabled(haveEvent && !table.selectedRows().isEmpty());
        absent.setEnabled(haveEvent && !table.selectedRows().isEmpty());
        allPresent.setEnabled(haveEvent && table.visibleCount() > 0);
    }

    @Override
    public void refresh() {
        String keep = selectedEventId();
        read(() -> {
            List<Fmt.Option> options = new ArrayList<>();
            for (Event event : service().eventsManagedBy(user())) {
                if (!event.getDate().isAfter(LocalDate.now())) {      // opens on the day itself
                    options.add(new Fmt.Option(event.getId(), event.getId() + " - " + event.getName()
                            + " (" + event.getDate() + ")"));
                }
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
            if (options.isEmpty()) {
                summary.setText("No event is happening today or finished yet.");
            }
            loadRows();
        });
    }

    private void loadRows() {
        String eventId = selectedEventId();
        updateButtons();
        if (eventId == null) {
            table.setRows(new ArrayList<>());
            return;
        }
        read(() -> {
            Event event = service().findEvent(eventId);
            List<Object[]> rows = new ArrayList<>();
            int attended = 0;
            int missed = 0;
            for (String studentId : event.getParticipantIds()) {
                User u = service().findUser(studentId);
                RegistrationStatus status = service().findRegistration(studentId, eventId).getStatus();
                if (status == RegistrationStatus.ATTENDED) {
                    attended++;
                } else if (status == RegistrationStatus.ABSENT) {
                    missed++;
                }
                rows.add(new Object[] {studentId, u == null ? "-" : u.getName(),
                    u == null ? "-" : u.getEmail(), status.name()});
            }
            String text = attended + " present, " + missed + " absent, "
                    + (rows.size() - attended - missed) + " not marked yet.";
            return new Object[] {rows, text};
        }, result -> {
            @SuppressWarnings("unchecked")
            List<Object[]> rows = (List<Object[]>) result[0];
            table.setRows(rows);
            summary.setText(String.valueOf(result[1]));
            updateButtons();
        });
    }

    /** Marks the selected rows, or every visible row when everyone is true. */
    private void mark(boolean isPresent, boolean everyone) {
        String eventId = selectedEventId();
        if (eventId == null) {
            return;
        }
        List<Object[]> chosen = new ArrayList<>();
        if (everyone) {
            for (Object[] row : table.allRows()) {
                chosen.add(row);
            }
        } else {
            chosen.addAll(table.selectedRows());
        }
        if (chosen.isEmpty()) {
            return;
        }
        if (everyone && !Messages.confirm(this, "Mark everyone present",
                "Mark all " + chosen.size() + " students as present?")) {
            return;
        }
        List<String> ids = new ArrayList<>();
        for (Object[] row : chosen) {
            ids.add(String.valueOf(row[0]));
        }
        write(() -> {
            for (String id : ids) {
                // present is a Boolean object, which the service unboxes
                service().markAttendance(user(), eventId, id, Boolean.valueOf(isPresent));
            }
            return ids.size();
        }, count -> {
            ok("Attendance saved for " + count + " student(s)");
            loadRows();
        });
    }
}
