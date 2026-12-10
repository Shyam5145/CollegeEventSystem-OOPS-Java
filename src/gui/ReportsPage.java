package gui;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import javax.swing.BorderFactory;
import javax.swing.JComboBox;
import javax.swing.JFileChooser;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;

import db.ReportQueries;
import models.Club;
import models.Event;
import models.RegistrationStatus;
import models.Role;
import models.User;
import services.CampusService;
import services.JdbcDataManager;

/** Screen 11: activity reports for administrators (everything) and coordinators (own clubs). */
public class ReportsPage extends Page {
    private static final long serialVersionUID = 1L;

    /** Numbers and rows computed on the background thread. */
    private static final class Report {
        final List<Object[]> byClub = new ArrayList<>();
        final List<Object[]> byEvent = new ArrayList<>();
        List<String> text = new ArrayList<>();
        int clubs;
        int events;
        int registrations;
        double fees;
    }

    private final boolean admin;
    private final StatCard clubsCard = new StatCard("Clubs", Theme.PRIMARY);
    private final StatCard eventsCard = new StatCard("Events", Theme.INFO);
    private final StatCard seatsCard = new StatCard("Registrations", Theme.SUCCESS);
    private final StatCard feesCard = new StatCard("Fees recorded", Theme.WARNING);

    private final CardLayout cards = new CardLayout();
    private final JPanel body = new JPanel(cards);
    private final ModernButton clubTab = new ModernButton("By club", ModernButton.Kind.PRIMARY);
    private final ModernButton eventTab = new ModernButton("By event", ModernButton.Kind.GHOST);
    private final ModernButton textTab = new ModernButton("Text report", ModernButton.Kind.GHOST);
    private final DataTable byClub = new DataTable("ID", "Club", "Members", "Events",
            "Registrations", "Fees");
    private final DataTable byEvent = new DataTable("ID", "Event", "Club", "Date", "Seats",
            "Fill (%)", "Attended", "Absent", "Rating");
    private final JTextArea text = new JTextArea();
    private final ModernButton export = new ModernButton("Export CSV");
    private final ModernButton sqlTab = new ModernButton("SQL queries", ModernButton.Kind.GHOST);
    private final JComboBox<ReportQueries.Query> sqlChoice = new JComboBox<>(ReportQueries.Query.values());
    private final JTextArea sqlText = new JTextArea();
    private final JPanel sqlResult = new JPanel(new BorderLayout());
    private String shown = "club";

    public ReportsPage(AppContext ctx, AppShell shell) {
        super(ctx, shell);
        this.admin = ctx.user().getRole() == Role.ADMIN;

        JPanel tiles = new JPanel(new GridLayout(1, 4, 16, 0));
        tiles.setOpaque(false);
        tiles.add(clubsCard);
        tiles.add(eventsCard);
        tiles.add(seatsCard);
        tiles.add(feesCard);
        tiles.setPreferredSize(new Dimension(100, 104));

        byClub.widths(66, 200, 90, 90, 120, 110);
        byClub.setEmptyText("No clubs to report on");
        byEvent.widths(66, 160, 110, 100, 140, 80, 80, 70, 100);
        byEvent.setEmptyText("No events to report on");
        text.setEditable(false);
        text.setFont(Theme.mono(13f));
        text.setForeground(Theme.TEXT);
        text.setBorder(BorderFactory.createEmptyBorder(14, 16, 14, 16));
        Card textCard = new Card(new BorderLayout(0, 8));
        textCard.add(Card.title("Output of CampusService.activityReport()"), BorderLayout.NORTH);
        JScrollPane textScroll = new JScrollPane(text);
        textScroll.setBorder(BorderFactory.createLineBorder(Theme.LINE));
        textCard.add(textScroll, BorderLayout.CENTER);

        body.setOpaque(false);
        body.add(byClub, "club");
        body.add(byEvent, "event");
        body.add(textCard, "text");
        boolean database = admin && ctx.data() instanceof JdbcDataManager;
        if (database) {
            body.add(buildSqlCard(), "sql");
        }

        JPanel tabs = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 6, 0));
        tabs.setOpaque(false);
        tabs.setBorder(BorderFactory.createEmptyBorder(14, 0, 10, 0));
        tabs.add(clubTab);
        tabs.add(eventTab);
        if (admin) {
            tabs.add(textTab);
        }
        if (database) {
            tabs.add(sqlTab);
        }
        tabs.add(export);
        clubTab.addActionListener(e -> showTab("club"));
        eventTab.addActionListener(e -> showTab("event"));
        textTab.addActionListener(e -> showTab("text"));
        sqlTab.addActionListener(e -> {
            showTab("sql");
            runSql();
        });
        export.addActionListener(e -> export());

        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(tiles, BorderLayout.NORTH);
        top.add(tabs, BorderLayout.SOUTH);
        add(top, BorderLayout.NORTH);
        add(body, BorderLayout.CENTER);
    }

    @Override
    public String title() {
        return "Activity Reports";
    }

    @Override
    public String subtitle() {
        return admin ? "Members, events, registrations and fees for every club"
                : "Members, events, registrations and fees for your clubs";
    }

    private void showTab(String tab) {
        shown = tab;
        cards.show(body, tab);
        clubTab.setKind(tab.equals("club") ? ModernButton.Kind.PRIMARY : ModernButton.Kind.GHOST);
        eventTab.setKind(tab.equals("event") ? ModernButton.Kind.PRIMARY : ModernButton.Kind.GHOST);
        textTab.setKind(tab.equals("text") ? ModernButton.Kind.PRIMARY : ModernButton.Kind.GHOST);
        sqlTab.setKind(tab.equals("sql") ? ModernButton.Kind.PRIMARY : ModernButton.Kind.GHOST);
        export.setEnabled(tab.equals("club") || tab.equals("event"));
    }

    /** The "SQL queries" tab: pick a report, see its SQL, and run it through JDBC. */
    private JPanel buildSqlCard() {
        ModernButton run = new ModernButton("Run query", ModernButton.Kind.PRIMARY);
        run.addActionListener(e -> runSql());
        sqlChoice.addActionListener(e -> runSql());
        JPanel controls = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 8, 0));
        controls.setOpaque(false);
        controls.add(sqlChoice);
        controls.add(run);

        sqlText.setEditable(false);
        sqlText.setFont(Theme.mono(12f));
        sqlText.setForeground(Theme.TEXT);
        sqlText.setRows(9);
        sqlText.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));
        JScrollPane sqlScroll = new JScrollPane(sqlText);
        sqlScroll.setBorder(BorderFactory.createLineBorder(Theme.LINE));

        Card sqlCard = new Card(new BorderLayout(0, 8));
        sqlCard.add(Card.title("SQL sent through JDBC (PreparedStatement)"), BorderLayout.NORTH);
        sqlCard.add(sqlScroll, BorderLayout.CENTER);
        sqlCard.add(controls, BorderLayout.SOUTH);

        JPanel panel = new JPanel(new BorderLayout(0, 12));
        panel.setOpaque(false);
        sqlResult.setOpaque(false);
        panel.add(sqlCard, BorderLayout.NORTH);
        panel.add(sqlResult, BorderLayout.CENTER);
        return panel;
    }

    private void runSql() {
        ReportQueries.Query query = (ReportQueries.Query) sqlChoice.getSelectedItem();
        sqlText.setText(query.getSql());
        sqlText.setCaretPosition(0);
        ReportQueries reports = new ReportQueries();
        read(() -> reports.run(query), result -> {
            DataTable table = new DataTable(result.columns);
            table.setEmptyText("The query returned no rows");
            table.setRows(result.rows);
            sqlResult.removeAll();
            sqlResult.add(table, BorderLayout.CENTER);
            sqlResult.revalidate();
            sqlResult.repaint();
        });
    }

    @Override
    public void refresh() {
        read(this::buildReport, report -> {
            byClub.setRows(report.byClub);
            byEvent.setRows(report.byEvent);
            text.setText(String.join("\n", report.text));
            text.setCaretPosition(0);
            clubsCard.set("Clubs", String.valueOf(report.clubs), admin ? "all clubs" : "your clubs");
            eventsCard.set("Events", String.valueOf(report.events), "created so far");
            seatsCard.set("Registrations", String.valueOf(report.registrations), "seats booked");
            feesCard.set("Fees recorded", String.format("Rs.%.0f", report.fees),
                    "recorded, not collected");
        });
    }

    private Report buildReport() {
        CampusService s = service();
        User me = user();
        Map<String, String> clubNames = Fmt.clubNames(s);
        Report report = new Report();
        for (Club club : s.clubsByName().values()) {
            if (!s.canManage(me, club.getId())) {
                continue;
            }
            int eventCount = 0;
            Integer seats = 0;                     // wrapper types, as in activityReport()
            Double fees = 0.0;
            for (Event event : s.eventsByDate()) {
                if (event.getClubId().equals(club.getId())) {
                    eventCount++;
                    seats += event.getRegisteredCount();
                    fees += event.getRegisteredCount() * event.getFee();
                }
            }
            report.byClub.add(new Object[] {club.getId(), club.getName(),
                club.getSortedMemberIds().size(), eventCount, seats, new Fmt.Money(fees)});
            report.clubs++;
        }
        for (Event event : s.eventsManagedBy(me)) {
            int attended = 0;
            int absent = 0;
            for (String studentId : event.getParticipantIds()) {
                RegistrationStatus status = s.findRegistration(studentId, event.getId()).getStatus();
                if (status == RegistrationStatus.ATTENDED) {
                    attended++;
                } else if (status == RegistrationStatus.ABSENT) {
                    absent++;
                }
            }
            int fill = event.getCapacity() == 0 ? 0
                    : (int) Math.round(100.0 * event.getRegisteredCount() / event.getCapacity());
            report.byEvent.add(new Object[] {event.getId(), event.getName(),
                clubNames.getOrDefault(event.getClubId(), "-"), event.getDate(),
                new Fmt.Seats(event.getRegisteredCount(), event.getCapacity()), fill, attended,
                absent, Fmt.rating(event)});
            report.events++;
            report.registrations += event.getRegisteredCount();
            report.fees += event.getRegisteredCount() * event.getFee();
        }
        if (admin) {
            report.text = s.activityReport();
        }
        return report;
    }

    private void export() {
        DataTable source = shown.equals("club") ? byClub : byEvent;
        JFileChooser chooser = new JFileChooser();
        chooser.setSelectedFile(new File(shown.equals("club") ? "club-report.csv" : "event-report.csv"));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        File file = chooser.getSelectedFile();
        List<String> lines = source.csvLines();
        // file writing is slow-ish, so it runs off the Event Dispatch Thread too
        Async.read(ctx, this, () -> {
            Files.write(file.toPath(), lines, StandardCharsets.UTF_8);
            return file.getName();
        }, name -> ok("Saved " + name));
    }
}
