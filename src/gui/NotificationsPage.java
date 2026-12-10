package gui;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.util.ArrayList;
import java.util.List;

import javax.swing.JPanel;

/**
 * Notifications delivered by the background NotificationDispatcher thread (registration
 * confirmed, a seat opened up, event cancelled...).
 */
public class NotificationsPage extends Page {
    private static final long serialVersionUID = 1L;

    private final FeedPanel feed = new FeedPanel("You have no notifications");

    public NotificationsPage(AppContext ctx, AppShell shell) {
        super(ctx, shell);
        Card card = new Card(new BorderLayout(0, 10));
        JPanel head = new JPanel(new BorderLayout());
        head.setOpaque(false);
        head.add(Card.title("Your latest notifications"), BorderLayout.WEST);
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        buttons.setOpaque(false);
        ModernButton reload = new ModernButton("Refresh");
        reload.addActionListener(e -> refresh());
        buttons.add(reload);
        head.add(buttons, BorderLayout.EAST);
        card.add(head, BorderLayout.NORTH);
        card.add(feed, BorderLayout.CENTER);
        add(card, BorderLayout.CENTER);
    }

    @Override
    public String title() {
        return "Notifications";
    }

    @Override
    public String subtitle() {
        return "The most recent 20 messages sent to you";
    }

    @Override
    public void refresh() {
        read(() -> {
            // wait until the notification thread has delivered everything queued so far
            service().flushNotifications();
            return new ArrayList<>(user().getInbox());
        }, inbox -> {
            List<FeedPanel.Item> items = new ArrayList<>();
            for (String line : inbox) {
                items.add(FeedPanel.parseNotice(line));
            }
            feed.setItems(items);
            shell.markNotificationsSeen(inbox);
        });
    }
}
