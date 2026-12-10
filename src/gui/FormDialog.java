package gui;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Window;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Date;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.JTextField;
import javax.swing.SpinnerDateModel;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingUtilities;
import javax.swing.text.JTextComponent;

/**
 * Base class of every pop-up form. A subclass adds its fields in the constructor, calls
 * finish(), and implements submit(): validate, call the backend, then close() or fail().
 */
public abstract class FormDialog extends JDialog {
    private static final long serialVersionUID = 1L;

    protected final AppContext ctx;
    private final JPanel fields = new JPanel(new GridBagLayout());
    private final JLabel error = Theme.label(" ", Font.PLAIN, 12.5f, Theme.DANGER);
    private final ModernButton ok;
    private final ModernButton cancel = new ModernButton("Cancel");
    private int row = 0;

    protected FormDialog(Window owner, AppContext ctx, String title, String subtitle,
                         String okText) {
        super(owner, title, ModalityType.APPLICATION_MODAL);
        this.ctx = ctx;
        this.ok = new ModernButton(okText, ModernButton.Kind.PRIMARY);

        JPanel root = new JPanel(new BorderLayout(0, 14));
        root.setBackground(java.awt.Color.WHITE);
        root.setBorder(BorderFactory.createEmptyBorder(22, 26, 18, 26));

        JPanel head = new JPanel(new BorderLayout(0, 4));
        head.setOpaque(false);
        head.add(Theme.label(title, Font.BOLD, 18f, Theme.TEXT), BorderLayout.NORTH);
        if (subtitle != null && !subtitle.isEmpty()) {
            head.add(Theme.label("<html><body style='width:340px'>" + subtitle + "</body></html>",
                    Font.PLAIN, 12.5f, Theme.MUTED), BorderLayout.CENTER);
        }
        root.add(head, BorderLayout.NORTH);

        fields.setOpaque(false);
        root.add(fields, BorderLayout.CENTER);

        JPanel bottom = new JPanel(new BorderLayout(0, 8));
        bottom.setOpaque(false);
        bottom.add(error, BorderLayout.NORTH);
        JPanel buttons = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.RIGHT, 8, 0));
        buttons.setOpaque(false);
        buttons.add(cancel);
        buttons.add(ok);
        bottom.add(buttons, BorderLayout.SOUTH);
        root.add(bottom, BorderLayout.SOUTH);

        setContentPane(root);
        cancel.addActionListener(e -> dispose());
        ok.addActionListener(e -> {
            clearError();
            submit();
        });
        getRootPane().setDefaultButton(ok);
        getRootPane().registerKeyboardAction(e -> dispose(),
                javax.swing.KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_ESCAPE, 0),
                JComponent.WHEN_IN_FOCUSED_WINDOW);
    }

    /** Called when the OK button is pressed. Validate, then call the backend. */
    protected abstract void submit();

    // ----- building the form -----

    protected void addField(String label, JComponent field) {
        addPair(label, field, null, null);
    }

    /** Two fields side by side (the second pair may be null). */
    protected void addPair(String label1, JComponent field1, String label2, JComponent field2) {
        GridBagConstraints c = new GridBagConstraints();
        c.gridy = row++;
        c.insets = new Insets(0, 0, 2, 12);
        c.anchor = GridBagConstraints.WEST;
        c.gridx = 0;
        fields.add(Theme.label(label1, Font.BOLD, 12f, Theme.MUTED), c);
        if (label2 != null) {
            c.gridx = 1;
            c.insets = new Insets(0, 0, 2, 0);
            fields.add(Theme.label(label2, Font.BOLD, 12f, Theme.MUTED), c);
        }
        GridBagConstraints f = new GridBagConstraints();
        f.gridy = row++;
        f.weightx = 1;
        f.fill = GridBagConstraints.HORIZONTAL;
        f.insets = new Insets(0, 0, 12, label2 == null ? 0 : 12);
        f.gridx = 0;
        f.gridwidth = label2 == null ? 2 : 1;
        fields.add(field1, f);
        if (field2 != null) {
            f.gridx = 1;
            f.gridwidth = 1;
            f.insets = new Insets(0, 0, 12, 0);
            fields.add(field2, f);
        }
    }

    protected JTextField textField(String initial) {
        JTextField field = new JTextField(initial == null ? "" : initial, 24);
        Theme.styleField(field);
        return field;
    }

    protected <T> JComboBox<T> combo(T[] items) {
        JComboBox<T> box = new JComboBox<>(items);
        box.setFont(Theme.font(Font.PLAIN, 13f));
        box.setPreferredSize(new Dimension(box.getPreferredSize().width, 36));
        return box;
    }

    protected JSpinner numberSpinner(int value, int min, int max) {
        JSpinner spinner = new JSpinner(new SpinnerNumberModel(value, min, max, 1));
        spinner.setFont(Theme.font(Font.PLAIN, 13f));
        spinner.setPreferredSize(new Dimension(spinner.getPreferredSize().width, 36));
        return spinner;
    }

    /** A date picker as a spinner showing yyyy-MM-dd. */
    protected JSpinner dateSpinner(LocalDate initial) {
        Date start = Date.from(initial.atStartOfDay(ZoneId.systemDefault()).toInstant());
        JSpinner spinner = new JSpinner(new SpinnerDateModel(start, null, null,
                java.util.Calendar.DAY_OF_MONTH));
        spinner.setEditor(new JSpinner.DateEditor(spinner, "yyyy-MM-dd"));
        spinner.setFont(Theme.font(Font.PLAIN, 13f));
        spinner.setPreferredSize(new Dimension(spinner.getPreferredSize().width, 36));
        return spinner;
    }

    protected static LocalDate dateOf(JSpinner spinner) {
        try {
            spinner.commitEdit();                      // accept text typed into the editor
        } catch (java.text.ParseException e) {
            // keep the last valid value
        }
        return ((Date) spinner.getValue()).toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
    }

    protected void finish() {
        pack();
        setMinimumSize(new Dimension(440, getHeight()));
        setLocationRelativeTo(getOwner());
        SwingUtilities.invokeLater(() -> {
            for (java.awt.Component c : fields.getComponents()) {
                if (c instanceof JTextComponent && ((JTextComponent) c).isEditable()) {
                    c.requestFocusInWindow();
                    break;
                }
            }
        });
    }

    // ----- helpers for submit() -----

    protected static String text(JTextComponent field) {
        return field.getText().trim();
    }

    protected void fail(String message) {
        error.setText("<html><body style='width:340px'>" + message + "</body></html>");
        pack();
    }

    protected void clearError() {
        error.setText(" ");
    }

    protected void busy(boolean busy) {
        ok.setEnabled(!busy);
        cancel.setEnabled(!busy);
    }

    /** Standard error handling inside a form: show the backend message under the fields. */
    protected void fail(Throwable t) {
        busy(false);
        fail(Messages.titleFor(t) + ": " + t.getMessage());
    }

    protected JButton okButton() {
        return ok;
    }
}
