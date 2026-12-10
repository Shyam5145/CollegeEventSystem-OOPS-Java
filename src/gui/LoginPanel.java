package gui;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.util.function.Consumer;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;

import models.Student;
import models.User;
import utilities.StringUtils;

/** Screen 1: role-based login and student registration. */
public class LoginPanel extends JPanel {
    private static final long serialVersionUID = 1L;

    private final AppContext ctx;
    private final Consumer<User> onLogin;

    private final CardLayout forms = new CardLayout();
    private final JPanel formArea = new JPanel(forms);
    private final ModernButton signInTab = new ModernButton("Sign in", ModernButton.Kind.PRIMARY);
    private final ModernButton signUpTab = new ModernButton("Create student account",
            ModernButton.Kind.GHOST);   // setKind() swaps the highlight

    private final JTextField loginId = new JTextField(22);
    private final JPasswordField loginPassword = new JPasswordField(22);
    private final JLabel loginError = Theme.label(" ", Font.PLAIN, 12.5f, Theme.DANGER);
    private final ModernButton signIn = new ModernButton("Sign in", ModernButton.Kind.PRIMARY);

    private final JTextField regName = new JTextField(22);
    private final JTextField regEmail = new JTextField(22);
    private final JPasswordField regPassword = new JPasswordField(22);
    private final JPasswordField regConfirm = new JPasswordField(22);
    private final JComboBox<Integer> regYear = new JComboBox<>(new Integer[] {1, 2, 3, 4});
    private final JComboBox<Character> regSection = new JComboBox<>(
            new Character[] {'A', 'B', 'C', 'D', 'E', 'F', 'G', 'H'});
    private final JLabel regError = Theme.label(" ", Font.PLAIN, 12.5f, Theme.DANGER);
    private final ModernButton signUp = new ModernButton("Create account", ModernButton.Kind.PRIMARY);

    public LoginPanel(AppContext ctx, Consumer<User> onLogin) {
        super(new BorderLayout());
        this.ctx = ctx;
        this.onLogin = onLogin;
        add(buildBrandSide(), BorderLayout.WEST);
        add(buildFormSide(), BorderLayout.CENTER);
    }

    /** The button the window should treat as "Enter". */
    public javax.swing.JButton defaultButton() {
        return signIn;
    }

    // ----- left: branding -----

    private JPanel buildBrandSide() {
        JPanel brand = new JPanel() {
            private static final long serialVersionUID = 1L;

            @Override
            protected void paintComponent(Graphics graphics) {
                Graphics2D g = (Graphics2D) graphics.create();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g.setPaint(new GradientPaint(0, 0, new Color(0x1B2663), 0, getHeight(),
                        new Color(0x3B5BDB)));
                g.fillRect(0, 0, getWidth(), getHeight());
                g.setColor(new Color(255, 255, 255, 22));
                g.fillOval(-120, getHeight() - 260, 420, 420);
                g.fillOval(getWidth() - 160, -90, 260, 260);
                g.dispose();
            }
        };
        brand.setPreferredSize(new Dimension(470, 100));
        brand.setLayout(new GridBagLayout());
        JPanel text = new JPanel();
        text.setOpaque(false);
        text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
        text.add(Theme.label("COLLEGE", Font.BOLD, 13f, new Color(0xB8C4FF)));
        text.add(javax.swing.Box.createVerticalStrut(6));
        text.add(Theme.label("Event & Club", Font.BOLD, 38f, Color.WHITE));
        text.add(Theme.label("Management System", Font.BOLD, 38f, Color.WHITE));
        text.add(javax.swing.Box.createVerticalStrut(18));
        for (String line : new String[] {"Plan events and manage seats in real time",
            "Run clubs, members and announcements", "Track participation and attendance",
            "One place for admins, coordinators and students"}) {
            JLabel item = Theme.label("•   " + line, Font.PLAIN, 14f, new Color(0xDCE3FF));
            item.setBorder(BorderFactory.createEmptyBorder(4, 0, 4, 0));
            text.add(item);
        }
        brand.add(text);
        return brand;
    }

    // ----- right: forms -----

    private JPanel buildFormSide() {
        JPanel side = new JPanel(new GridBagLayout());
        side.setBackground(Theme.BG);
        Card card = new Card(new BorderLayout(0, 16));
        card.setBorder(BorderFactory.createEmptyBorder(26, 32, 26, 32));
        card.setPreferredSize(new Dimension(440, 520));

        JPanel head = new JPanel();
        head.setOpaque(false);
        head.setLayout(new BoxLayout(head, BoxLayout.Y_AXIS));
        head.add(Theme.label("Welcome", Font.BOLD, 26f, Theme.TEXT));
        head.add(javax.swing.Box.createVerticalStrut(4));
        head.add(Theme.label("Sign in with your ID or email.", Font.PLAIN, 13f, Theme.MUTED));
        head.add(javax.swing.Box.createVerticalStrut(14));
        JPanel tabs = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 6, 0));
        tabs.setOpaque(false);
        tabs.add(signInTab);
        tabs.add(signUpTab);
        tabs.setAlignmentX(LEFT_ALIGNMENT);
        head.add(tabs);
        card.add(head, BorderLayout.NORTH);

        formArea.setOpaque(false);
        formArea.add(buildSignIn(), "in");
        formArea.add(buildSignUp(), "up");
        card.add(formArea, BorderLayout.CENTER);

        signInTab.addActionListener(e -> showTab(true));
        signUpTab.addActionListener(e -> showTab(false));
        side.add(card);
        return side;
    }

    private void showTab(boolean signInTabSelected) {
        forms.show(formArea, signInTabSelected ? "in" : "up");
        loginError.setText(" ");
        regError.setText(" ");
        signInTab.setKind(signInTabSelected ? ModernButton.Kind.PRIMARY : ModernButton.Kind.GHOST);
        signUpTab.setKind(signInTabSelected ? ModernButton.Kind.GHOST : ModernButton.Kind.PRIMARY);
        getRootPane().setDefaultButton(signInTabSelected ? signIn : signUp);
    }

    private JPanel buildSignIn() {
        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        int row = 0;
        Theme.styleField(loginId);
        Theme.styleField(loginPassword);
        row = addRow(form, row, "User ID or email", loginId);
        row = addRow(form, row, "Password", loginPassword);

        JCheckBox show = new JCheckBox("Show password");
        show.setOpaque(false);
        show.setFont(Theme.font(Font.PLAIN, 12f));
        char hidden = loginPassword.getEchoChar();
        show.addActionListener(e -> loginPassword.setEchoChar(show.isSelected() ? (char) 0 : hidden));
        row = addRow(form, row, null, show);
        row = addRow(form, row, null, loginError);
        signIn.setPreferredSize(new Dimension(100, 42));
        row = addRow(form, row, null, signIn);

        JPanel demo = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 6, 0));
        demo.setOpaque(false);
        demo.add(Theme.label("Demo logins:", Font.PLAIN, 12f, Theme.MUTED));
        demo.add(chip("Admin", "A001", "admin123"));
        demo.add(chip("Coordinator", "C001", "coord123"));
        demo.add(chip("Student", "S001", "stud123"));
        row = addRow(form, row, null, demo);

        GridBagConstraints filler = new GridBagConstraints();
        filler.gridy = row;
        filler.weighty = 1;
        form.add(new JLabel(), filler);

        signIn.addActionListener(e -> doLogin());
        loginPassword.addActionListener(e -> doLogin());
        loginId.addActionListener(e -> loginPassword.requestFocusInWindow());
        return form;
    }

    private ModernButton chip(String text, String id, String password) {
        ModernButton chip = new ModernButton(text, ModernButton.Kind.GHOST);
        chip.setFont(Theme.font(Font.BOLD, 11.5f));
        chip.setPreferredSize(new Dimension(chip.getPreferredSize().width - 10, 28));
        chip.setToolTipText("Fills in " + id + " (sample data)");
        chip.addActionListener(e -> {
            loginId.setText(id);
            loginPassword.setText(password);
            loginError.setText(" ");
        });
        return chip;
    }

    private JPanel buildSignUp() {
        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        for (JTextField f : new JTextField[] {regName, regEmail, regPassword, regConfirm}) {
            Theme.styleField(f);
        }
        regYear.setFont(Theme.font(Font.PLAIN, 13f));
        regSection.setFont(Theme.font(Font.PLAIN, 13f));
        int row = 0;
        row = addRow(form, row, "Full name", regName);
        row = addRow(form, row, "Email", regEmail);
        row = addRow(form, row, "Password (6+ characters)", regPassword);
        row = addRow(form, row, "Confirm password", regConfirm);

        JPanel pair = new JPanel(new java.awt.GridLayout(1, 2, 12, 0));
        pair.setOpaque(false);
        pair.add(labelled("Year", regYear));
        pair.add(labelled("Section", regSection));
        row = addRow(form, row, null, pair);
        row = addRow(form, row, null, regError);
        signUp.setPreferredSize(new Dimension(100, 42));
        row = addRow(form, row, null, signUp);

        GridBagConstraints filler = new GridBagConstraints();
        filler.gridy = row;
        filler.weighty = 1;
        form.add(new JLabel(), filler);
        signUp.addActionListener(e -> doRegister());
        return form;
    }

    private JPanel labelled(String text, javax.swing.JComponent field) {
        JPanel panel = new JPanel(new BorderLayout(0, 3));
        panel.setOpaque(false);
        panel.add(Theme.label(text, Font.BOLD, 12f, Theme.MUTED), BorderLayout.NORTH);
        panel.add(field, BorderLayout.CENTER);
        return panel;
    }

    private int addRow(JPanel form, int row, String label, javax.swing.JComponent field) {
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.anchor = GridBagConstraints.NORTHWEST;
        if (label != null) {
            c.gridy = row++;
            c.insets = new Insets(0, 0, 3, 0);
            form.add(Theme.label(label, Font.BOLD, 12f, Theme.MUTED), c);
        }
        c.gridy = row++;
        c.insets = new Insets(0, 0, 12, 0);
        form.add(field, c);
        return row;
    }

    // ----- actions -----

    private void doLogin() {
        String id = loginId.getText().trim();
        String password = new String(loginPassword.getPassword());
        if (id.isEmpty() || password.isEmpty()) {
            loginError.setText("Enter your ID (or email) and password.");
            return;
        }
        loginError.setText(" ");
        signIn.setEnabled(false);
        Async.run(ctx, this, false, () -> ctx.service().login(id, password), user -> {
            signIn.setEnabled(true);
            loginPassword.setText("");
            onLogin.accept(user);
        }, error -> {
            signIn.setEnabled(true);
            loginError.setText(error.getMessage());      // InvalidLoginException text
        });
    }

    private void doRegister() {
        String name = regName.getText().trim();
        String email = regEmail.getText().trim();
        String password = new String(regPassword.getPassword());
        String confirm = new String(regConfirm.getPassword());
        String problem = null;
        if (!interfaces.Manageable.isValidName(name)) {
            problem = "Name needs at least 3 characters.";
        } else if (!StringUtils.isValidEmail(email)) {
            problem = "Enter a valid email address.";
        } else if (password.length() < 6) {
            problem = "Password needs at least 6 characters.";
        } else if (!password.equals(confirm)) {
            problem = "The two passwords do not match.";
        }
        if (problem != null) {
            regError.setText(problem);
            return;
        }
        regError.setText(" ");
        int year = (Integer) regYear.getSelectedItem();
        char section = (Character) regSection.getSelectedItem();
        signUp.setEnabled(false);
        Async.write(ctx, this, () -> ctx.service().registerStudent(name, email, password, year,
                section), (Student student) -> {
            signUp.setEnabled(true);
            Messages.info(this, "Account created", "Welcome, " + student.getName()
                    + "!\nYour student ID is " + student.getId()
                    + ".\nUse it (or your email) to sign in.");
            for (JTextField f : new JTextField[] {regName, regEmail, regPassword, regConfirm}) {
                f.setText("");
            }
            loginId.setText(student.getId());
            showTab(true);
            loginPassword.requestFocusInWindow();
        }, error -> {
            signUp.setEnabled(true);
            regError.setText(Messages.titleFor(error) + ": " + error.getMessage());
        });
    }
}
