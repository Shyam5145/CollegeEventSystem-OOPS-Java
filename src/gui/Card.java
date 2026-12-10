package gui;

import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.LayoutManager;
import java.awt.RenderingHints;

import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;

/** A white rounded panel with a thin border. The basic building block of every screen. */
public class Card extends JPanel {
    private static final long serialVersionUID = 1L;
    private static final int RADIUS = 16;

    public Card(LayoutManager layout) {
        super(layout);
        setOpaque(false);
        setBorder(new EmptyBorder(16, 18, 16, 18));
    }

    public Card() {
        this(new java.awt.BorderLayout());
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(Theme.CARD);
        g.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, RADIUS, RADIUS);
        g.setColor(Theme.LINE);
        g.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, RADIUS, RADIUS);
        g.dispose();
        super.paintComponent(graphics);
    }

    /** Small helper for a card title row. */
    public static javax.swing.JLabel title(String text) {
        return Theme.label(text, java.awt.Font.BOLD, 15f, Theme.TEXT);
    }

    /** Colour swatch helper used by stat cards. */
    static Color soft(Color base) {
        return new Color(base.getRed(), base.getGreen(), base.getBlue(), 30);
    }
}
