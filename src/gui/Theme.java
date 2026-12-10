package gui;

import java.awt.Color;
import java.awt.Font;
import java.awt.GraphicsEnvironment;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.UIManager;
import javax.swing.border.Border;
import javax.swing.plaf.FontUIResource;
import javax.swing.text.JTextComponent;

/** Colours, fonts and small style helpers used by every screen. */
public final class Theme {
    public static final Color PRIMARY = new Color(0x3B5BDB);
    public static final Color PRIMARY_DARK = new Color(0x2F49B5);
    public static final Color PRIMARY_SOFT = new Color(0xE8EDFF);
    public static final Color SIDEBAR = new Color(0x182150);
    public static final Color SIDEBAR_HOVER = new Color(0x232F6B);
    public static final Color SIDEBAR_ACTIVE = new Color(0x2E3C8C);
    public static final Color SIDEBAR_TEXT = new Color(0xC3CAEA);
    public static final Color BG = new Color(0xF3F5FA);
    public static final Color CARD = Color.WHITE;
    public static final Color LINE = new Color(0xE2E6EF);
    public static final Color TEXT = new Color(0x1F2937);
    public static final Color MUTED = new Color(0x6B7280);
    public static final Color SUCCESS = new Color(0x12985A);
    public static final Color WARNING = new Color(0xD98200);
    public static final Color DANGER = new Color(0xD64545);
    public static final Color INFO = new Color(0x2B7DE9);

    private static final String FAMILY = pickFamily();

    private Theme() {
    }

    private static String pickFamily() {
        Set<String> installed = new HashSet<>(Arrays.asList(
                GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames()));
        for (String name : new String[] {"Segoe UI", "SF Pro Text", "Helvetica Neue", "Inter",
            "Open Sans", "Roboto"}) {
            if (installed.contains(name)) {
                return name;
            }
        }
        return Font.SANS_SERIF;
    }

    public static Font font(int style, float size) {
        return new Font(FAMILY, style, 1).deriveFont(style, size);
    }

    public static Font mono(float size) {
        return new Font(Font.MONOSPACED, Font.PLAIN, 1).deriveFont(size);
    }

    /** Applies the cross-platform (Metal) look and feel with our colours and fonts. */
    public static void install() {
        try {
            javax.swing.plaf.metal.MetalLookAndFeel.setCurrentTheme(new CampusTheme());
            UIManager.setLookAndFeel(new javax.swing.plaf.metal.MetalLookAndFeel());
        } catch (Exception e) {
            // keep the default look; the app still works
        }
        UIManager.put("Panel.background", BG);
        UIManager.put("ComboBox.background", Color.WHITE);
        UIManager.put("ComboBox.selectionBackground", PRIMARY_SOFT);
        UIManager.put("ComboBox.selectionForeground", TEXT);
        UIManager.put("List.selectionBackground", PRIMARY_SOFT);
        UIManager.put("List.selectionForeground", TEXT);
        UIManager.put("Spinner.background", Color.WHITE);
        UIManager.put("OptionPane.background", Color.WHITE);
        UIManager.put("OptionPane.messageForeground", TEXT);
        UIManager.put("ToggleButton.select", PRIMARY_SOFT);
        UIManager.put("ScrollBarUI", SlimScrollBarUI.class.getName());   // a reference, so javac compiles it
        UIManager.put("ScrollBar.width", 12);
    }

    /** Flat blue theme for the Metal look and feel. */
    private static final class CampusTheme extends javax.swing.plaf.metal.DefaultMetalTheme {
        private final javax.swing.plaf.ColorUIResource p1 = new javax.swing.plaf.ColorUIResource(PRIMARY);
        private final javax.swing.plaf.ColorUIResource p2 = new javax.swing.plaf.ColorUIResource(0x9DB1FF);
        private final javax.swing.plaf.ColorUIResource p3 = new javax.swing.plaf.ColorUIResource(PRIMARY_SOFT);
        private final javax.swing.plaf.ColorUIResource s1 = new javax.swing.plaf.ColorUIResource(0xB9C1D6);
        private final javax.swing.plaf.ColorUIResource s2 = new javax.swing.plaf.ColorUIResource(0xD3D9E6);
        private final javax.swing.plaf.ColorUIResource s3 = new javax.swing.plaf.ColorUIResource(0xEEF1F8);

        @Override
        public String getName() {
            return "Campus";
        }

        @Override
        protected javax.swing.plaf.ColorUIResource getPrimary1() {
            return p1;
        }

        @Override
        protected javax.swing.plaf.ColorUIResource getPrimary2() {
            return p2;
        }

        @Override
        protected javax.swing.plaf.ColorUIResource getPrimary3() {
            return p3;
        }

        @Override
        protected javax.swing.plaf.ColorUIResource getSecondary1() {
            return s1;
        }

        @Override
        protected javax.swing.plaf.ColorUIResource getSecondary2() {
            return s2;
        }

        @Override
        protected javax.swing.plaf.ColorUIResource getSecondary3() {
            return s3;
        }

        private FontUIResource plain() {
            return new FontUIResource(font(Font.PLAIN, 13f));
        }

        @Override
        public FontUIResource getControlTextFont() {
            return plain();
        }

        @Override
        public FontUIResource getSystemTextFont() {
            return plain();
        }

        @Override
        public FontUIResource getUserTextFont() {
            return plain();
        }

        @Override
        public FontUIResource getMenuTextFont() {
            return plain();
        }

        @Override
        public FontUIResource getWindowTitleFont() {
            return new FontUIResource(font(Font.BOLD, 13f));
        }

        @Override
        public FontUIResource getSubTextFont() {
            return new FontUIResource(font(Font.PLAIN, 12f));
        }
    }

    public static JLabel label(String text, int style, float size, Color color) {
        JLabel label = new JLabel(text);
        label.setFont(font(style, size));
        label.setForeground(color);
        return label;
    }

    /** Rounded-looking input field: thin border and padding, accent border while focused. */
    public static void styleField(JTextComponent field) {
        field.setFont(font(Font.PLAIN, 13f));
        field.setForeground(TEXT);
        field.setBackground(Color.WHITE);
        field.setCaretColor(PRIMARY);
        field.setBorder(fieldBorder(LINE));
        field.addFocusListener(new java.awt.event.FocusAdapter() {
            @Override
            public void focusGained(java.awt.event.FocusEvent e) {
                field.setBorder(fieldBorder(PRIMARY));
            }

            @Override
            public void focusLost(java.awt.event.FocusEvent e) {
                field.setBorder(fieldBorder(LINE));
            }
        });
    }

    private static Border fieldBorder(Color line) {
        return BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(line, 1),
                BorderFactory.createEmptyBorder(7, 10, 7, 10));
    }

    /** Colour for a status word, or null when the text is not a status. */
    public static Color statusColor(String text) {
        if (text == null) {
            return null;
        }
        switch (text.toUpperCase()) {
            case "REGISTERED":
            case "APPROVED":
            case "OPEN":
            case "ACTIVE":
                return SUCCESS;
            case "WAITLISTED":
            case "PENDING":
            case "FULL":
                return WARNING;
            case "ATTENDED":
            case "TODAY":
            case "MEMBER":
                return INFO;
            case "ABSENT":
            case "REJECTED":
                return DANGER;
            case "CANCELLED":
            case "COMPLETED":
                return MUTED;
            default:
                return null;
        }
    }
}
