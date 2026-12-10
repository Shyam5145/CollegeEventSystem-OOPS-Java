package gui;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Window;
import java.util.ArrayList;
import java.util.List;

import javax.swing.JComboBox;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;

import models.Club;
import models.ClubCoordinator;
import models.Registration;
import models.Student;
import services.CampusService;
import utilities.StringUtils;

/** Admin only: manage students and club coordinators. */
public class PeoplePage extends Page {
    private static final long serialVersionUID = 1L;

    private final CardLayout cards = new CardLayout();
    private final JPanel body = new JPanel(cards);
    private final ModernButton studentsTab = new ModernButton("Students", ModernButton.Kind.PRIMARY);
    private final ModernButton coordinatorsTab = new ModernButton("Coordinators", ModernButton.Kind.GHOST);

    private final DataTable students = new DataTable("ID", "Name", "Email", "Year", "Section",
            "Clubs", "Seats");
    private final ModernButton addStudent = new ModernButton("Add student", ModernButton.Kind.PRIMARY);
    private final ModernButton details = new ModernButton("View details");

    private final DataTable coordinators = new DataTable("ID", "Name", "Email", "Clubs");
    private final ModernButton addCoordinator = new ModernButton("Add coordinator",
            ModernButton.Kind.PRIMARY);

    public PeoplePage(AppContext ctx, AppShell shell) {
        super(ctx, shell);
        students.widths(66, 170, 210, 60, 70, 60, 60);
        students.setEmptyText("No students yet");
        students.addFilter("Year", 3, "All", "1", "2", "3", "4");
        students.addAction(addStudent);
        students.addAction(details);
        students.onSelectionChanged(() -> details.setEnabled(students.selected() != null));
        students.onDoubleClick(this::showDetails);
        details.setEnabled(false);
        addStudent.addActionListener(e -> new PersonDialog(window(), true).setVisible(true));
        details.addActionListener(e -> showDetails());

        coordinators.widths(66, 170, 220, 260);
        coordinators.setEmptyText("No coordinators yet");
        coordinators.addAction(addCoordinator);
        addCoordinator.addActionListener(e -> new PersonDialog(window(), false).setVisible(true));

        body.setOpaque(false);
        body.add(students, "students");
        body.add(coordinators, "coordinators");

        JPanel tabs = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 6, 0));
        tabs.setOpaque(false);
        tabs.setBorder(javax.swing.BorderFactory.createEmptyBorder(0, 0, 10, 0));
        tabs.add(studentsTab);
        tabs.add(coordinatorsTab);
        studentsTab.addActionListener(e -> showTab(true));
        coordinatorsTab.addActionListener(e -> showTab(false));
        add(tabs, BorderLayout.NORTH);
        add(body, BorderLayout.CENTER);
    }

    @Override
    public String title() {
        return "Students & Coordinators";
    }

    @Override
    public String subtitle() {
        return "Add accounts and see who is involved in what";
    }

    private void showTab(boolean studentsSelected) {
        cards.show(body, studentsSelected ? "students" : "coordinators");
        studentsTab.setKind(studentsSelected ? ModernButton.Kind.PRIMARY : ModernButton.Kind.GHOST);
        coordinatorsTab.setKind(studentsSelected ? ModernButton.Kind.GHOST : ModernButton.Kind.PRIMARY);
    }

    @Override
    public void refresh() {
        read(() -> {
            CampusService s = service();
            List<Object[]> studentRows = new ArrayList<>();
            for (Student student : s.students()) {
                studentRows.add(new Object[] {student.getId(), student.getName(), student.getEmail(),
                    String.valueOf(student.getYear()), String.valueOf(student.getSection()),
                    clubsOf(s, student.getId()).size(), seatsOf(s, student.getId())});
            }
            List<Object[]> coordinatorRows = new ArrayList<>();
            for (ClubCoordinator c : s.coordinators()) {
                List<String> names = new ArrayList<>();
                for (Club club : s.clubsByName().values()) {
                    if (club.getCoordinatorId().equals(c.getId())) {
                        names.add(club.getName());
                    }
                }
                coordinatorRows.add(new Object[] {c.getId(), c.getName(), c.getEmail(),
                    names.isEmpty() ? "-" : String.join(", ", names)});
            }
            return new List<?>[] {studentRows, coordinatorRows};
        }, result -> {
            @SuppressWarnings("unchecked")
            List<Object[]> studentRows = (List<Object[]>) result[0];
            @SuppressWarnings("unchecked")
            List<Object[]> coordinatorRows = (List<Object[]>) result[1];
            students.setRows(studentRows);
            coordinators.setRows(coordinatorRows);
        });
    }

    private static List<String> clubsOf(CampusService s, String studentId) {
        List<String> names = new ArrayList<>();
        for (Club club : s.clubsByName().values()) {
            if (club.hasMember(studentId)) {
                names.add(club.getName());
            }
        }
        return names;
    }

    private static int seatsOf(CampusService s, String studentId) {
        int seats = 0;
        for (Registration r : s.registrationsOf(studentId)) {
            if (r.getStatus().holdsSeat()) {
                seats++;
            }
        }
        return seats;
    }

    private void showDetails() {
        Object[] row = students.selected();
        if (row == null) {
            return;
        }
        String id = String.valueOf(row[0]);
        read(() -> {
            CampusService s = service();
            Student student = s.findStudent(id);
            List<Object[]> rows = new ArrayList<>();
            for (String club : clubsOf(s, id)) {
                rows.add(new Object[] {"Club", club, "MEMBER"});
            }
            for (Registration r : s.registrationsOf(id)) {
                rows.add(new Object[] {"Event", s.findEvent(r.getEventId()).getName(),
                    r.getStatus().name()});
            }
            return new Object[] {student.getProfile(), rows};
        }, result -> {
            @SuppressWarnings("unchecked")
            List<Object[]> rows = (List<Object[]>) result[1];
            TableDialog.show(window(), id + " - details", String.valueOf(result[0]),
                    new String[] {"Type", "Name", "Status"}, rows);
        });
    }

    /** Add a student (isStudent) or a coordinator. */
    private final class PersonDialog extends FormDialog {
        private static final long serialVersionUID = 1L;
        private final boolean isStudent;
        private final JTextField name = textField("");
        private final JTextField email = textField("");
        private final JPasswordField password = new JPasswordField(24);
        private final JComboBox<Integer> year = combo(new Integer[] {1, 2, 3, 4});
        private final JComboBox<Character> section = combo(
                new Character[] {'A', 'B', 'C', 'D', 'E', 'F', 'G', 'H'});

        PersonDialog(Window owner, boolean isStudent) {
            super(owner, PeoplePage.this.ctx, isStudent ? "Add student" : "Add coordinator",
                    isStudent ? "Creates a student account. The ID is generated for you."
                            : "Creates a club coordinator account who can then run clubs and events.",
                    isStudent ? "Add student" : "Add coordinator");
            this.isStudent = isStudent;
            Theme.styleField(password);
            addField("Full name", name);
            addField("Email", email);
            addField("Password (6+ characters)", password);
            if (isStudent) {
                addPair("Year", year, "Section", section);
            }
            finish();
        }

        @Override
        protected void submit() {
            String newName = text(name);
            String newEmail = text(email);
            String newPassword = new String(password.getPassword());
            if (!interfaces.Manageable.isValidName(newName)) {
                fail("Name needs at least 3 characters.");
                return;
            }
            if (!StringUtils.isValidEmail(newEmail)) {
                fail("Enter a valid email address.");
                return;
            }
            if (newPassword.length() < 6) {
                fail("Password needs at least 6 characters.");
                return;
            }
            busy(true);
            if (isStudent) {
                int newYear = (Integer) year.getSelectedItem();
                char newSection = (Character) section.getSelectedItem();
                Async.write(ctx, this, () -> service().registerStudent(newName, newEmail, newPassword,
                        newYear, newSection), student -> {
                    dispose();
                    ok("Student " + student.getId() + " added");
                    refresh();
                }, this::fail);
            } else {
                Async.write(ctx, this, () -> service().addCoordinator(user(), newName, newEmail,
                        newPassword), coordinator -> {
                    dispose();
                    ok("Coordinator " + coordinator.getId() + " added");
                    refresh();
                }, this::fail);
            }
        }
    }
}
