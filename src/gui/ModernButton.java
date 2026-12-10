package gui;

import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

import javax.swing.JButton;

/** A flat, rounded button painted by hand so it looks the same on every look and feel. */
public class ModernButton extends JButton {
    private static final long serialVersionUID = 1L;

    /** Visual style of the button. */
    public enum Kind { PRIMARY, SECONDARY, SUCCESS, DANGER, GHOST }

    private Kind kind;

    public ModernButton(String text) {
        this(text, Kind.SECONDARY);
    }

    public ModernButton(String text, Kind kind) {
        super(text);
        this.kind = kind;
        setFont(Theme.font(java.awt.Font.BOLD, 12.5f));
        setContentAreaFilled(false);
        setBorderPainted(false);
        setFocusPainted(false);
        setOpaque(false);
        setRolloverEnabled(true);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
    }

    /** Changes the style, for example to highlight the selected tab. */
    public void setKind(Kind kind) {
        this.kind = kind;
        repaint();
    }

    @Override
    public Dimension getPreferredSize() {
        FontMetrics fm = getFontMetrics(getFont());
        return new Dimension(fm.stringWidth(getText()) + 30, 36);
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        boolean hover = getModel().isRollover();
        boolean down = getModel().isPressed();
        Color fill;
        Color text;
        Color border = null;
        if (!isEnabled()) {
            fill = kind == Kind.GHOST ? new Color(0, 0, 0, 0) : new Color(0xEEF0F5);
            text = new Color(0xA3AAB8);
        } else {
            switch (kind) {
                case PRIMARY:
                    fill = down ? Theme.PRIMARY_DARK.darker() : hover ? Theme.PRIMARY_DARK : Theme.PRIMARY;
                    text = Color.WHITE;
                    break;
                case SUCCESS:
                    fill = hover ? Theme.SUCCESS.darker() : Theme.SUCCESS;
                    text = Color.WHITE;
                    break;
                case DANGER:
                    fill = hover ? Theme.DANGER.darker() : Theme.DANGER;
                    text = Color.WHITE;
                    break;
                case GHOST:
                    fill = hover ? Theme.PRIMARY_SOFT : new Color(0, 0, 0, 0);
                    text = Theme.PRIMARY;
                    break;
                default:
                    fill = down ? new Color(0xE8EBF3) : hover ? new Color(0xF3F5FB) : Color.WHITE;
                    text = Theme.TEXT;
                    border = new Color(0xD3D9E6);
            }
        }
        g.setColor(fill);
        g.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 10, 10);
        if (border != null) {
            g.setColor(border);
            g.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 10, 10);
        }
        g.setFont(getFont());
        g.setColor(text);
        FontMetrics fm = g.getFontMetrics();
        int x = (getWidth() - fm.stringWidth(getText())) / 2;
        int y = (getHeight() - fm.getHeight()) / 2 + fm.getAscent();
        g.drawString(getText(), x, y);
        g.dispose();
    }
}
