package gui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.Scrollable;

/** A scrolling list of message cards: used for announcements and notifications. */
public class FeedPanel extends JPanel {
    private static final long serialVersionUID = 1L;

    /** One message: a source tag, a date and the text. */
    public static final class Item {
        final String tag;
        final String date;
        final String text;

        public Item(String tag, String date, String text) {
            this.tag = tag;
            this.date = date;
            this.text = text;
        }
    }

    private final ListBody body = new ListBody();
    private final JScrollPane scroll;
    private final String emptyText;

    public FeedPanel(String emptyText) {
        super(new BorderLayout());
        this.emptyText = emptyText;
        setOpaque(false);
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        body.setOpaque(false);
        scroll = new JScrollPane(body);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        add(scroll, BorderLayout.CENTER);
        setItems(java.util.Collections.emptyList());
    }

    public void setItems(List<Item> items) {
        body.removeAll();
        if (items.isEmpty()) {
            JLabel empty = Theme.label(emptyText, Font.PLAIN, 13f, Theme.MUTED);
            empty.setBorder(BorderFactory.createEmptyBorder(24, 8, 8, 8));
            body.add(empty);
        }
        for (Item item : items) {
            body.add(new Row(item));
            body.add(javax.swing.Box.createVerticalStrut(8));
        }
        body.revalidate();
        body.repaint();
        javax.swing.SwingUtilities.invokeLater(() -> scroll.getVerticalScrollBar().setValue(0));
    }

    /** Lets the list fill the viewport width instead of scrolling sideways. */
    private static final class ListBody extends JPanel implements Scrollable {
        private static final long serialVersionUID = 1L;
        private int lastWidth = -1;

        ListBody() {
            addComponentListener(new java.awt.event.ComponentAdapter() {
                @Override
                public void componentResized(java.awt.event.ComponentEvent e) {
                    if (getWidth() != lastWidth) {       // wrapped text changes the heights
                        lastWidth = getWidth();
                        for (java.awt.Component c : getComponents()) {
                            c.invalidate();
                        }
                        revalidate();
                    }
                }
            });
        }

        @Override
        public Dimension getPreferredScrollableViewportSize() {
            return getPreferredSize();
        }

        @Override
        public int getScrollableUnitIncrement(Rectangle r, int orientation, int direction) {
            return 16;
        }

        @Override
        public int getScrollableBlockIncrement(Rectangle r, int orientation, int direction) {
            return 80;
        }

        @Override
        public boolean getScrollableTracksViewportWidth() {
            return true;
        }

        @Override
        public boolean getScrollableTracksViewportHeight() {
            return false;
        }
    }

    private static final class Row extends JPanel {
        private static final long serialVersionUID = 1L;

        Row(Item item) {
            super(new BorderLayout(0, 6));
            setOpaque(false);
            setBorder(BorderFactory.createEmptyBorder(12, 16, 12, 16));
            JPanel top = new JPanel(new BorderLayout());
            top.setOpaque(false);
            JLabel tag = Theme.label(item.tag, Font.BOLD, 11.5f, Theme.PRIMARY);
            top.add(tag, BorderLayout.WEST);
            top.add(Theme.label(item.date, Font.PLAIN, 11.5f, Theme.MUTED), BorderLayout.EAST);
            add(top, BorderLayout.NORTH);
            text.setText(item.text);
            text.setEditable(false);
            text.setOpaque(false);
            text.setLineWrap(true);
            text.setWrapStyleWord(true);
            text.setFont(Theme.font(Font.PLAIN, 13f));
            text.setForeground(Theme.TEXT);
            text.setBorder(null);
            add(text, BorderLayout.CENTER);
        }

        private final JTextArea text = new JTextArea();

        /** The text wraps to the width we are given, so the height has to be worked out here. */
        @Override
        public Dimension getPreferredSize() {
            java.awt.Container parent = getParent();
            int width = parent != null && parent.getWidth() > 0 ? parent.getWidth() : 420;
            text.setSize(Math.max(100, width - 34), Short.MAX_VALUE);
            Dimension inner = super.getPreferredSize();
            return new Dimension(width, inner.height);
        }

        @Override
        public Dimension getMaximumSize() {
            return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(new Color(0xF7F8FC));
            g.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 12, 12);
            g.setColor(Theme.LINE);
            g.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 12, 12);
            g.dispose();
            super.paintComponent(graphics);
        }
    }

    /** Splits "2026-12-01 [Coding Club] Message" into an Item. */
    public static Item parseAnnouncement(String line) {
        int open = line.indexOf(" [");
        int close = open < 0 ? -1 : line.indexOf("] ", open);
        if (open < 0 || close < 0) {
            return new Item("Announcement", "", line);
        }
        return new Item(line.substring(open + 2, close), line.substring(0, open),
                line.substring(close + 2));
    }

    /** Splits "SENDER: message" (the Notifiable format) into an Item. */
    public static Item parseNotice(String line) {
        int colon = line.indexOf(": ");
        if (colon < 0) {
            return new Item("NOTICE", "", line);
        }
        return new Item(line.substring(0, colon), "", line.substring(colon + 2));
    }
}
