package gui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;

/** A statistic tile: small label, big number and a hint line, with a coloured accent. */
public class StatCard extends Card {
    private static final long serialVersionUID = 1L;

    private final Color accent;
    private final JLabel label = Theme.label("", Font.PLAIN, 12.5f, Theme.MUTED);
    private final JLabel value = Theme.label("-", Font.BOLD, 28f, Theme.TEXT);
    private final JLabel hint = Theme.label(" ", Font.PLAIN, 12f, Theme.MUTED);

    public StatCard(String labelText, Color accent) {
        super(new BorderLayout());
        this.accent = accent;
        label.setText(labelText);
        JPanel stack = new JPanel();
        stack.setOpaque(false);
        stack.setLayout(new BoxLayout(stack, BoxLayout.Y_AXIS));
        stack.add(label);
        stack.add(javax.swing.Box.createVerticalStrut(4));
        stack.add(value);
        stack.add(javax.swing.Box.createVerticalStrut(2));
        stack.add(hint);
        add(stack, BorderLayout.CENTER);
        setBorder(javax.swing.BorderFactory.createEmptyBorder(16, 22, 14, 14));
    }

    public void set(String labelText, String valueText, String hintText) {
        label.setText(labelText);
        value.setText(valueText);
        hint.setText(hintText == null || hintText.isEmpty() ? " " : hintText);
    }

    @Override
    public Dimension getMinimumSize() {
        return new Dimension(120, 96);
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(accent);
        g.fillRoundRect(10, 18, 5, getHeight() - 38, 5, 5);   // accent bar on the left
        g.dispose();
    }
}
