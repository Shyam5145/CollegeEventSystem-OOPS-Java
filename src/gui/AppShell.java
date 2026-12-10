package gui;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.Timer;

import models.Administrator;
import models.Role;
import models.User;

/**
 * The window content after login: sidebar navigation on the left, a header on top and a
 * CardLayout in the middle that shows one Page at a time. Which pages exist depends on the
 * role of the logged-in user.
 */
public class AppShell extends JPanel {
    private static final long serialVersionUID = 1L;

    private final AppContext ctx;
    private final Runnable onLogout;
    private final User user;

    private final Map<String, Page> pages = new LinkedHashMap<>();
    private final Map<String, NavButton> navButtons = new LinkedHashMap<>();
    private final CardLayout cards = new CardLayout();
    private final JPanel content = new JPanel(cards);
    private final JLabel title = Theme.label("", Font.BOLD, 22f, Theme.TEXT);
    private final JLabel subtitle = Theme.label(" ", Font.PLAIN, 13f, Theme.MUTED);
    private final Toast toast = new Toast();
    private final Timer toastTimer;
    private final Timer inboxTimer;
    private String current;
    private String seenTop;

    public AppShell(AppContext ctx, Runnable onLogout) {
        super(new BorderLayout());
        this.ctx = ctx;
        this.onLogout = onLogout;
        this.user = ctx.user();
        setOpaque(true);
        setBackground(Theme.BG);

        buildPages(user.getRole());
        add(buildSidebar(), BorderLayout.WEST);

        JPanel main = new JPanel(new BorderLayout());
        main.setOpaque(false);
        main.add(buildHeader(), BorderLayout.NORTH);
        content.setOpaque(false);
        content.setBorder(BorderFactory.createEmptyBorder(4, 28, 24, 28));
        for (Map.Entry<String, Page> entry : pages.entrySet()) {
            content.add(entry.getValue(), entry.getKey());
        }
        main.add(content, BorderLayout.CENTER);
        add(main, BorderLayout.CENTER);

        toastTimer = new Timer(4500, e -> toast.setVisible(false));
        toastTimer.setRepeats(false);
        // poll the inbox: the notification thread delivers messages in the background
        inboxTimer = new Timer(2500, e -> updateUnread());
    }

    // ----- pages per role (polymorphism: each role gets its own dashboard class) -----

    private void buildPages(Role role) {
        switch (role) {
            case ADMIN:
                pages.put("dashboard", new AdminDashboardPage(ctx, this));
                pages.put("clubs", new ClubsPage(ctx, this));
                pages.put("events", new EventsPage(ctx, this));
                pages.put("people", new PeoplePage(ctx, this));
                pages.put("participants", new ParticipantsPage(ctx, this));
                pages.put("attendance", new AttendancePage(ctx, this));
                pages.put("announcements", new AnnouncementsPage(ctx, this));
                pages.put("reports", new ReportsPage(ctx, this));
                pages.put("notifications", new NotificationsPage(ctx, this));
                pages.put("demo", new ConcurrencyDemoPage(ctx, this));
                break;
            case COORDINATOR:
                pages.put("dashboard", new CoordinatorDashboardPage(ctx, this));
                pages.put("clubs", new ClubsPage(ctx, this));
                pages.put("events", new EventsPage(ctx, this));
                pages.put("participants", new ParticipantsPage(ctx, this));
                pages.put("attendance", new AttendancePage(ctx, this));
                pages.put("announcements", new AnnouncementsPage(ctx, this));
                pages.put("reports", new ReportsPage(ctx, this));
                pages.put("notifications", new NotificationsPage(ctx, this));
                break;
            default:
                pages.put("dashboard", new StudentDashboardPage(ctx, this));
                pages.put("clubs", new ClubsPage(ctx, this));
                pages.put("events", new EventRegistrationPage(ctx, this));
                pages.put("announcements", new AnnouncementsPage(ctx, this));
                pages.put("notifications", new NotificationsPage(ctx, this));
        }
    }

    private static String navLabel(String key, Role role) {
        switch (key) {
            case "dashboard":
                return "Dashboard";
            case "clubs":
                return role == Role.COORDINATOR ? "My Clubs" : "Clubs";
            case "events":
                return role == Role.STUDENT ? "Events & Registration" : "Events";
            case "people":
                return "Students & Coordinators";
            case "participants":
                return "Participants";
            case "attendance":
                return "Attendance";
            case "announcements":
                return "Announcements";
            case "reports":
                return "Activity Reports";
            case "notifications":
                return "Notifications";
            default:
                return "Concurrency Demo";
        }
    }

    // ----- sidebar -----

    private JPanel buildSidebar() {
        JPanel side = new JPanel(new BorderLayout());
        side.setBackground(Theme.SIDEBAR);
        side.setPreferredSize(new Dimension(252, 100));

        JPanel brand = new JPanel(new BorderLayout(12, 0));
        brand.setOpaque(false);
        brand.setBorder(BorderFactory.createEmptyBorder(24, 22, 18, 16));
        brand.add(new Logo(), BorderLayout.WEST);
        JPanel names = new JPanel();
        names.setOpaque(false);
        names.setLayout(new BoxLayout(names, BoxLayout.Y_AXIS));
        names.add(Theme.label("Campus Events", Font.BOLD, 16f, Color.WHITE));
        names.add(Theme.label("Event & Club Manager", Font.PLAIN, 11.5f, Theme.SIDEBAR_TEXT));
        brand.add(names, BorderLayout.CENTER);
        side.add(brand, BorderLayout.NORTH);

        JPanel nav = new JPanel();
        nav.setOpaque(false);
        nav.setLayout(new BoxLayout(nav, BoxLayout.Y_AXIS));
        nav.setBorder(BorderFactory.createEmptyBorder(4, 12, 4, 12));
        for (String key : pages.keySet()) {
            NavButton button = new NavButton(navLabel(key, user.getRole()));
            button.addActionListener(e -> show(key));
            navButtons.put(key, button);
            nav.add(button);
            nav.add(javax.swing.Box.createVerticalStrut(3));
        }
        side.add(nav, BorderLayout.CENTER);
        side.add(buildUserCard(), BorderLayout.SOUTH);
        return side;
    }

    private JPanel buildUserCard() {
        JPanel box = new JPanel(new BorderLayout(0, 10));
        box.setOpaque(false);
        box.setBorder(BorderFactory.createEmptyBorder(12, 18, 20, 18));

        JPanel who = new JPanel(new BorderLayout(10, 0));
        who.setOpaque(false);
        who.add(new Avatar(Fmt.initial(user.getName())), BorderLayout.WEST);
        JPanel text = new JPanel();
        text.setOpaque(false);
        text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
        text.add(Theme.label(user.getName(), Font.BOLD, 13f, Color.WHITE));
        String role = user.getRole().name().charAt(0) + user.getRole().name().substring(1).toLowerCase();
        text.add(Theme.label(role + "  ·  " + user.getId(), Font.PLAIN, 11.5f,
                Theme.SIDEBAR_TEXT));
        who.add(text, BorderLayout.CENTER);
        box.add(who, BorderLayout.CENTER);

        JButton logout = new ModernButton("Log out", ModernButton.Kind.SECONDARY);
        logout.addActionListener(e -> {
            if (user instanceof Administrator && !Messages.confirm(this, "Log out",
                    "Log out now? The undo history is cleared when you log out.")) {
                return;
            }
            onLogout.run();
        });
        logout.setPreferredSize(new Dimension(100, 36));
        box.add(logout, BorderLayout.SOUTH);
        return box;
    }

    // ----- header -----

    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout(16, 0));
        header.setOpaque(false);
        header.setBorder(BorderFactory.createEmptyBorder(22, 28, 14, 28));
        JPanel text = new JPanel();
        text.setOpaque(false);
        text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
        text.add(title);
        text.add(javax.swing.Box.createVerticalStrut(2));
        text.add(subtitle);
        header.add(text, BorderLayout.CENTER);

        JPanel right = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.RIGHT, 10, 0));
        right.setOpaque(false);
        toast.setVisible(false);
        right.add(toast);
        if (user instanceof Administrator) {
            ModernButton undo = new ModernButton("Undo last action");
            undo.setToolTipText("Reverses the last club or event change made in this session");
            undo.addActionListener(e -> undo());
            right.add(undo);
        }
        header.add(right, BorderLayout.EAST);
        return header;
    }

    private void undo() {
        Administrator admin = (Administrator) user;
        Async.write(ctx, this, () -> ctx.service().undo(admin), message -> {
            toast(message, true);
            refreshCurrent();
        });
    }

    // ----- navigation -----

    public void start() {
        show("dashboard");
        inboxTimer.start();
        updateUnread();
    }

    public void stop() {
        inboxTimer.stop();
        toastTimer.stop();
    }

    public void show(String key) {
        Page page = pages.get(key);
        if (page == null) {
            return;
        }
        current = key;
        cards.show(content, key);
        for (Map.Entry<String, NavButton> entry : navButtons.entrySet()) {
            entry.getValue().setActive(entry.getKey().equals(key));
        }
        title.setText(page.title());
        subtitle.setText(page.subtitle().isEmpty() ? " " : page.subtitle());
        page.refresh();
    }

    /** Opens another page and gives it a value (for example an event ID). */
    public void navigate(String key, Object argument) {
        Page page = pages.get(key);
        if (page != null) {
            page.onNavigate(argument);
        }
        show(key);
    }

    public void refreshCurrent() {
        if (current != null) {
            Page page = pages.get(current);
            subtitle.setText(page.subtitle().isEmpty() ? " " : page.subtitle());
            page.refresh();
        }
        updateUnread();
    }

    // ----- toast message -----

    public void toast(String message, boolean success) {
        toast.show(message, success ? Theme.SUCCESS : Theme.DANGER);
        toastTimer.restart();
    }

    // ----- unread notifications -----

    public void markNotificationsSeen(List<String> inbox) {
        seenTop = inbox.isEmpty() ? null : inbox.get(0);
        updateUnread();
    }

    private void updateUnread() {
        List<String> inbox = new ArrayList<>(user.getInbox());    // a thread-safe copy
        int unread;
        if (inbox.isEmpty()) {
            unread = 0;
        } else if (seenTop == null) {
            unread = inbox.size();
        } else {
            int index = inbox.indexOf(seenTop);
            unread = index < 0 ? inbox.size() : index;
        }
        NavButton button = navButtons.get("notifications");
        if (button != null) {
            button.setBadge(unread);
        }
    }

    // ----- small painted components -----

    /** Sidebar entry. */
    private static final class NavButton extends JButton {
        private static final long serialVersionUID = 1L;
        private boolean selected;
        private int badge;

        NavButton(String text) {
            super(text);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setOpaque(false);
            setRolloverEnabled(true);
            setHorizontalAlignment(LEFT);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setFont(Theme.font(Font.PLAIN, 13.5f));
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
            setPreferredSize(new Dimension(220, 42));
        }

        void setActive(boolean selected) {
            this.selected = selected;
            repaint();
        }

        void setBadge(int badge) {
            if (badge != this.badge) {
                this.badge = badge;
                repaint();
            }
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                    RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            if (selected) {
                g.setColor(Theme.SIDEBAR_ACTIVE);
                g.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);
                g.setColor(new Color(0x9DB1FF));
                g.fillRoundRect(0, 10, 4, getHeight() - 20, 4, 4);
            } else if (getModel().isRollover()) {
                g.setColor(Theme.SIDEBAR_HOVER);
                g.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);
            }
            g.setFont(Theme.font(selected ? Font.BOLD : Font.PLAIN, 13.5f));
            g.setColor(selected ? Color.WHITE : Theme.SIDEBAR_TEXT);
            FontMetrics fm = g.getFontMetrics();
            g.drawString(getText(), 20, (getHeight() - fm.getHeight()) / 2 + fm.getAscent());
            if (badge > 0) {
                String text = badge > 99 ? "99+" : String.valueOf(badge);
                g.setFont(Theme.font(Font.BOLD, 11f));
                FontMetrics bm = g.getFontMetrics();
                int w = Math.max(22, bm.stringWidth(text) + 14);
                int x = getWidth() - w - 12;
                g.setColor(Theme.DANGER);
                g.fillRoundRect(x, (getHeight() - 20) / 2, w, 20, 20, 20);
                g.setColor(Color.WHITE);
                g.drawString(text, x + (w - bm.stringWidth(text)) / 2,
                        (getHeight() - bm.getHeight()) / 2 + bm.getAscent());
            }
            g.dispose();
        }
    }

    /** Rounded logo tile in the sidebar. */
    private static final class Logo extends JPanel {
        private static final long serialVersionUID = 1L;

        Logo() {
            setOpaque(false);
            setPreferredSize(new Dimension(42, 42));
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                    RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g.setPaint(new java.awt.GradientPaint(0, 0, new Color(0x6F8BFF), 42, 42,
                    new Color(0x3B5BDB)));
            g.fillRoundRect(0, 0, 42, 42, 14, 14);
            g.setColor(Color.WHITE);
            g.setFont(Theme.font(Font.BOLD, 16f));
            FontMetrics fm = g.getFontMetrics();
            g.drawString("CE", (42 - fm.stringWidth("CE")) / 2, (42 - fm.getHeight()) / 2 + fm.getAscent());
            g.dispose();
        }
    }

    /** Round avatar with the user's initial. */
    private static final class Avatar extends JPanel {
        private static final long serialVersionUID = 1L;
        private final String letter;

        Avatar(String letter) {
            this.letter = letter;
            setOpaque(false);
            setPreferredSize(new Dimension(38, 38));
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                    RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g.setColor(new Color(0x4C63D2));
            g.fillOval(0, 0, 38, 38);
            g.setColor(Color.WHITE);
            g.setFont(Theme.font(Font.BOLD, 15f));
            FontMetrics fm = g.getFontMetrics();
            g.drawString(letter, (38 - fm.stringWidth(letter)) / 2,
                    (38 - fm.getHeight()) / 2 + fm.getAscent());
            g.dispose();
        }
    }

    /** The success / error pill in the header. */
    private static final class Toast extends JLabel {
        private static final long serialVersionUID = 1L;
        private Color color = Theme.SUCCESS;

        Toast() {
            setFont(Theme.font(Font.BOLD, 12.5f));
            setForeground(Color.WHITE);
            setBorder(BorderFactory.createEmptyBorder(8, 16, 8, 16));
            setOpaque(false);
        }

        void show(String message, Color color) {
            this.color = color;
            setText(message);
            setVisible(true);
            revalidate();
            repaint();
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(color);
            g.fillRoundRect(0, 0, getWidth(), getHeight(), getHeight(), getHeight());
            g.dispose();
            super.paintComponent(graphics);
        }
    }
}
