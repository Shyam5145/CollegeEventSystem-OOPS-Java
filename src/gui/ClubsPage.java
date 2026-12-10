package gui;

import java.util.ArrayList;
import java.util.List;

import javax.swing.JComboBox;
import javax.swing.JTextField;

import java.awt.BorderLayout;
import java.awt.Window;

import javax.swing.JTextArea;

import models.Club;
import models.ClubStatus;
import models.Role;
import models.Student;
import models.User;
import services.CampusService;

/**
 * Screen 5: club management. The same page serves all three roles; the columns and buttons
 * change with the role of the logged-in user.
 */
public class ClubsPage extends Page {
    private static final long serialVersionUID = 1L;

    private final Role role;
    private final DataTable table;
    private final ModernButton add = new ModernButton("Add club", ModernButton.Kind.PRIMARY);
    private final ModernButton edit = new ModernButton("Edit");
    private final ModernButton delete = new ModernButton("Delete", ModernButton.Kind.DANGER);
    private final ModernButton approve = new ModernButton("Approve", ModernButton.Kind.SUCCESS);
    private final ModernButton reject = new ModernButton("Reject");
    private final ModernButton members = new ModernButton("View members");
    private final ModernButton join = new ModernButton("Join club", ModernButton.Kind.PRIMARY);

    public ClubsPage(AppContext ctx, AppShell shell) {
        super(ctx, shell);
        this.role = ctx.user().getRole();
        table = new DataTable("ID", "Club", "Description", "Coordinator", "Members",
                role == Role.STUDENT ? "Membership" : "Status");
        table.widths(66, 170, 300, 140, 80, 110);
        table.setEmptyText("No clubs to show");
        if (role != Role.STUDENT) {
            table.addFilter("Status", 5, "All", "Approved", "Pending", "Rejected");
        }
        buildButtons();
        add(table, BorderLayout.CENTER);
        table.onSelectionChanged(this::updateButtons);
        updateButtons();
    }

    @Override
    public String title() {
        return role == Role.COORDINATOR ? "My Clubs" : "Clubs";
    }

    @Override
    public String subtitle() {
        switch (role) {
            case ADMIN:
                return "Create, edit and approve clubs";
            case COORDINATOR:
                return "Manage your clubs or request a new one";
            default:
                return "Find a club and join it";
        }
    }

    private void buildButtons() {
        if (role == Role.ADMIN) {
            table.addAction(add);
            table.addAction(edit);
            table.addAction(delete);
            table.addAction(approve);
            table.addAction(reject);
            table.addAction(members);
        } else if (role == Role.COORDINATOR) {
            add.setText("Request new club");
            table.addAction(add);
            table.addAction(edit);
            table.addAction(members);
        } else {
            table.addAction(join);
        }
        add.addActionListener(e -> addClub());
        edit.addActionListener(e -> editClub());
        delete.addActionListener(e -> deleteClub());
        approve.addActionListener(e -> review(true));
        reject.addActionListener(e -> review(false));
        members.addActionListener(e -> showMembers());
        join.addActionListener(e -> joinClub());
        table.onDoubleClick(() -> {
            if (role == Role.STUDENT) {
                joinClub();
            } else {
                editClub();
            }
        });
    }

    private void updateButtons() {
        Object[] row = table.selected();
        boolean any = row != null;
        String status = any ? String.valueOf(row[5]) : "";
        edit.setEnabled(any);
        delete.setEnabled(any);
        members.setEnabled(any);
        approve.setEnabled(any && status.equals(ClubStatus.PENDING.name()));
        reject.setEnabled(any && status.equals(ClubStatus.PENDING.name()));
        join.setEnabled(any && !status.equals("MEMBER"));
        edit.setEnabled(any && (role == Role.ADMIN || status.equals(ClubStatus.APPROVED.name())
                || status.equals(ClubStatus.PENDING.name())));
    }

    @Override
    public void refresh() {
        read(() -> {
            CampusService s = service();
            User me = user();
            List<Object[]> rows = new ArrayList<>();
            for (Club club : s.clubsByName().values()) {          // TreeMap: sorted by name
                if (role == Role.STUDENT && club.getStatus() != ClubStatus.APPROVED) {
                    continue;
                }
                if (role == Role.COORDINATOR && !s.canManage(me, club.getId())) {
                    continue;
                }
                User owner = s.findUser(club.getCoordinatorId());
                Object last = role == Role.STUDENT
                        ? (club.hasMember(me.getId()) ? "MEMBER" : "-")
                        : club.getStatus().name();
                rows.add(new Object[] {club.getId(), club.getName(), club.getDescription(),
                    owner == null ? "-" : owner.getName(), club.getSortedMemberIds().size(), last});
            }
            return rows;
        }, table::setRows);
    }

    // ----- actions -----

    private void addClub() {
        if (role == Role.ADMIN) {
            read(() -> {
                List<Fmt.Option> options = new ArrayList<>();
                for (models.ClubCoordinator c : service().coordinators()) {
                    options.add(new Fmt.Option(c.getId(), c.getId() + " - " + c.getName()));
                }
                return options;
            }, options -> {
                if (options.isEmpty()) {
                    Messages.warn(this, "No coordinators",
                            "Add a coordinator first (Students & Coordinators page).");
                    return;
                }
                new ClubDialog(window(), null, options).setVisible(true);
            });
        } else {
            new ClubDialog(window(), null, null).setVisible(true);
        }
    }

    private void editClub() {
        Object[] row = table.selected();
        if (row != null) {
            new ClubDialog(window(), row, null).setVisible(true);
        }
    }

    private void deleteClub() {
        Object[] row = table.selected();
        if (row == null) {
            return;
        }
        String id = String.valueOf(row[0]);
        if (!Messages.confirm(this, "Delete club", "Delete \"" + row[1] + "\"?\n\nIts events, "
                + "registrations and announcements are removed too. You can bring everything "
                + "back with \"Undo last action\" until you log out.")) {
            return;
        }
        write(() -> {
            service().deleteClub(user(), id);
            return null;
        }, v -> {
            ok("Club deleted (Undo is available)");
            shell.refreshCurrent();
        });
    }

    private void review(boolean approveIt) {
        Object[] row = table.selected();
        if (row == null) {
            return;
        }
        String id = String.valueOf(row[0]);
        String name = String.valueOf(row[1]);
        if (!approveIt && !Messages.confirm(this, "Reject club request",
                "Reject the request for \"" + name + "\"? The coordinator is notified.")) {
            return;
        }
        write(() -> {
            service().reviewClub(user(), id, approveIt);
            return null;
        }, v -> {
            ok(name + (approveIt ? " approved" : " rejected"));
            refresh();
        });
    }

    private void joinClub() {
        Object[] row = table.selected();
        if (row == null || "MEMBER".equals(String.valueOf(row[5]))) {
            return;
        }
        String id = String.valueOf(row[0]);
        String name = String.valueOf(row[1]);
        write(() -> {
            service().joinClub((Student) user(), id);
            return null;
        }, v -> {
            ok("You joined " + name);
            refresh();
        });
    }

    private void showMembers() {
        Object[] row = table.selected();
        if (row == null) {
            return;
        }
        String id = String.valueOf(row[0]);
        String name = String.valueOf(row[1]);
        read(() -> {
            List<Object[]> rows = new ArrayList<>();
            for (String studentId : service().findClub(id).getSortedMemberIds()) {   // TreeSet
                User u = service().findUser(studentId);
                rows.add(new Object[] {studentId, u == null ? "-" : u.getName(),
                    u == null ? "-" : u.getEmail()});
            }
            return rows;
        }, rows -> TableDialog.show(window(), name + " - members",
                rows.size() + " member(s)", new String[] {"ID", "Name", "Email"}, rows));
    }

    // ----- add / edit form -----

    /** Add (row == null) or edit (row = the selected table row). */
    private final class ClubDialog extends FormDialog {
        private static final long serialVersionUID = 1L;
        private final Object[] existing;
        private final JTextField name;
        private final JTextArea description = new JTextArea(4, 24);
        private final JComboBox<Fmt.Option> coordinator;

        ClubDialog(Window owner, Object[] existing, List<Fmt.Option> coordinators) {
            super(owner, ClubsPage.this.ctx, existing == null
                    ? (role == Role.ADMIN ? "Add club" : "Request a new club") : "Edit club",
                    existing == null && role != Role.ADMIN
                            ? "The administrator has to approve your request before the club is open."
                            : "Names need at least 3 characters.",
                    existing == null ? (role == Role.ADMIN ? "Add club" : "Send request") : "Save");
            this.existing = existing;
            name = textField(existing == null ? "" : String.valueOf(existing[1]));
            addField("Club name", name);
            description.setLineWrap(true);
            description.setWrapStyleWord(true);
            description.setText(existing == null ? "" : String.valueOf(existing[2]));
            Theme.styleField(description);
            addField("Description", new javax.swing.JScrollPane(description));
            if (coordinators != null) {
                coordinator = combo(coordinators.toArray(new Fmt.Option[0]));
                addField("Coordinator", coordinator);
            } else {
                coordinator = null;
            }
            finish();
        }

        @Override
        protected void submit() {
            String newName = text(name);
            String newDescription = text(description);
            if (!interfaces.Manageable.isValidName(newName)) {
                fail("Club name needs at least 3 characters.");
                return;
            }
            if (newDescription.isEmpty()) {
                fail("Please add a short description.");
                return;
            }
            busy(true);
            if (existing == null) {
                String owner = coordinator == null ? user().getId()
                        : ((Fmt.Option) coordinator.getSelectedItem()).id;
                Async.write(ctx, this, () -> service().createClub(user(), newName, newDescription,
                        owner), club -> {
                    dispose();
                    ok(role == Role.ADMIN ? "Club " + club.getId() + " added"
                            : "Request " + club.getId() + " sent to the administrator");
                    refresh();
                }, this::fail);
            } else {
                String id = String.valueOf(existing[0]);
                Async.write(ctx, this, () -> {
                    service().updateClub(user(), id, newName, newDescription);
                    return null;
                }, v -> {
                    dispose();
                    ok("Club updated");
                    refresh();
                }, this::fail);
            }
        }
    }
}
