package gui;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import javax.swing.BorderFactory;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;

import models.Announcement;
import models.Club;
import models.Role;
import models.Student;

/**
 * Screen 10: announcements. Managers get a composer and the list of what was sent; students
 * get the feed of announcements meant for them (college-wide and from clubs they joined).
 */
public class AnnouncementsPage extends Page {
    private static final long serialVersionUID = 1L;
    private static final int MAX_LENGTH = 300;

    private final boolean manager;
    private final FeedPanel feed = new FeedPanel("No announcements yet");
    private final JComboBox<Fmt.Option> target = new JComboBox<>();
    private final JTextArea message = new JTextArea(6, 24);
    private final JLabel counter = Theme.label("0 / " + MAX_LENGTH, Font.PLAIN, 12f, Theme.MUTED);
    private final JLabel error = Theme.label(" ", Font.PLAIN, 12.5f, Theme.DANGER);
    private final ModernButton send = new ModernButton("Send announcement", ModernButton.Kind.PRIMARY);

    public AnnouncementsPage(AppContext ctx, AppShell shell) {
        super(ctx, shell);
        this.manager = ctx.user().getRole() != Role.STUDENT;

        Card listCard = new Card(new BorderLayout(0, 10));
        listCard.add(Card.title(manager ? "Sent announcements" : "Announcements for you"),
                BorderLayout.NORTH);
        listCard.add(feed, BorderLayout.CENTER);

        if (!manager) {
            add(listCard, BorderLayout.CENTER);
            return;
        }
        Card composer = buildComposer();
        composer.setPreferredSize(new Dimension(400, 100));
        JPanel row = new JPanel(new GridBagLayout());
        row.setOpaque(false);
        GridBagConstraints c = new GridBagConstraints();
        c.fill = GridBagConstraints.BOTH;
        c.weighty = 1;
        c.gridx = 0;
        c.weightx = 0;
        c.insets = new Insets(0, 0, 0, 16);
        row.add(composer, c);
        c.gridx = 1;
        c.weightx = 1;
        c.insets = new Insets(0, 0, 0, 0);
        row.add(listCard, c);
        add(row, BorderLayout.CENTER);
    }

    private Card buildComposer() {
        Card card = new Card(new BorderLayout(0, 12));
        card.add(Card.title("New announcement"), BorderLayout.NORTH);

        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        target.setFont(Theme.font(Font.PLAIN, 13f));
        target.setPreferredSize(new Dimension(100, 36));
        message.setLineWrap(true);
        message.setWrapStyleWord(true);
        Theme.styleField(message);
        JScrollPane messageScroll = new JScrollPane(message);
        messageScroll.setBorder(BorderFactory.createEmptyBorder());

        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.anchor = GridBagConstraints.NORTHWEST;
        c.gridy = 0;
        c.insets = new Insets(0, 0, 3, 0);
        form.add(Theme.label("Send to", Font.BOLD, 12f, Theme.MUTED), c);
        c.gridy = 1;
        c.insets = new Insets(0, 0, 12, 0);
        form.add(target, c);
        c.gridy = 2;
        c.insets = new Insets(0, 0, 3, 0);
        form.add(Theme.label("Message", Font.BOLD, 12f, Theme.MUTED), c);
        c.gridy = 3;
        c.weighty = 1;
        c.fill = GridBagConstraints.BOTH;
        c.insets = new Insets(0, 0, 4, 0);
        form.add(messageScroll, c);
        c.gridy = 4;
        c.weighty = 0;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new Insets(0, 0, 8, 0);
        JPanel under = new JPanel(new BorderLayout());
        under.setOpaque(false);
        under.add(Theme.label("Capital letter and full stop are added for you",
                Font.PLAIN, 11.5f, Theme.MUTED), BorderLayout.WEST);
        under.add(counter, BorderLayout.EAST);
        form.add(under, c);
        c.gridy = 5;
        form.add(error, c);
        card.add(form, BorderLayout.CENTER);
        card.add(send, BorderLayout.SOUTH);

        message.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            @Override
            public void insertUpdate(javax.swing.event.DocumentEvent e) {
                typed();
            }

            @Override
            public void removeUpdate(javax.swing.event.DocumentEvent e) {
                typed();
            }

            @Override
            public void changedUpdate(javax.swing.event.DocumentEvent e) {
                typed();
            }
        });
        send.addActionListener(e -> send());
        return card;
    }

    private void typed() {
        int length = message.getText().length();
        counter.setText(length + " / " + MAX_LENGTH);
        counter.setForeground(length > MAX_LENGTH ? Theme.DANGER : Theme.MUTED);
    }

    @Override
    public String title() {
        return "Announcements";
    }

    @Override
    public String subtitle() {
        return manager ? "Tell students what is happening" : "News from the college and your clubs";
    }

    @Override
    public void refresh() {
        read(() -> {
            List<FeedPanel.Item> items = new ArrayList<>();
            List<Fmt.Option> options = new ArrayList<>();
            if (manager) {
                Map<String, String> clubs = Fmt.clubNames(service());
                List<Announcement> all = service().announcements();
                for (int i = all.size() - 1; i >= 0; i--) {             // newest first
                    Announcement a = all.get(i);
                    if (service().canManage(user(), a.getClubId())) {
                        items.add(new FeedPanel.Item(clubs.getOrDefault(a.getClubId(), "College-wide"),
                                a.getDate().toString(), a.getMessage()));
                    }
                }
                if (user().getRole() == Role.ADMIN) {
                    options.add(new Fmt.Option(Announcement.COLLEGE, "Whole college (all students)"));
                }
                for (Club club : service().clubsByName().values()) {
                    if (service().canManage(user(), club.getId())) {
                        options.add(new Fmt.Option(club.getId(), club.getName() + " (members only)"));
                    }
                }
            } else {
                for (String line : service().announcementsFor((Student) user())) {
                    items.add(FeedPanel.parseAnnouncement(line));
                }
            }
            return new Object[] {items, options};
        }, result -> {
            @SuppressWarnings("unchecked")
            List<FeedPanel.Item> items = (List<FeedPanel.Item>) result[0];
            feed.setItems(items);
            if (manager) {
                @SuppressWarnings("unchecked")
                List<Fmt.Option> options = (List<Fmt.Option>) result[1];
                Fmt.Option before = (Fmt.Option) target.getSelectedItem();
                target.removeAllItems();
                for (Fmt.Option option : options) {
                    target.addItem(option);
                    if (before != null && option.id.equals(before.id)) {
                        target.setSelectedItem(option);
                    }
                }
                send.setEnabled(!options.isEmpty());
            }
        });
    }

    private void send() {
        String text = message.getText().trim();
        Fmt.Option option = (Fmt.Option) target.getSelectedItem();
        if (option == null) {
            error.setText("You have no club to announce to yet.");
            return;
        }
        if (text.isEmpty()) {
            error.setText("Write a message first.");
            return;
        }
        if (text.length() > MAX_LENGTH) {
            error.setText("Please keep it under " + MAX_LENGTH + " characters.");
            return;
        }
        error.setText(" ");
        send.setEnabled(false);
        Async.write(ctx, this, () -> {
            service().announce(user(), option.id, text);
            return null;
        }, v -> {
            send.setEnabled(true);
            message.setText("");
            ok("Announcement sent");
            refresh();
        }, failure -> {
            send.setEnabled(true);
            error.setText(Messages.titleFor(failure) + ": " + failure.getMessage());
        });
    }
}
