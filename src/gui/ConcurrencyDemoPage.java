package gui;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTextArea;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingWorker;

import services.ConcurrencyDemo;

/**
 * Admin only: runs the existing ConcurrencyDemo (many threads, few seats) and shows what it
 * prints. It books a throw-away event, so saved data is never touched.
 */
public class ConcurrencyDemoPage extends Page {
    private static final long serialVersionUID = 1L;

    private final JSpinner students = new JSpinner(new SpinnerNumberModel(10, 2, 100, 1));
    private final JSpinner seats = new JSpinner(new SpinnerNumberModel(3, 1, 50, 1));
    private final JTextArea output = new JTextArea();
    private final ModernButton run = new ModernButton("Run demo", ModernButton.Kind.PRIMARY);
    private final JLabel result = Theme.label(" ", Font.BOLD, 14f, Theme.SUCCESS);

    public ConcurrencyDemoPage(AppContext ctx, AppShell shell) {
        super(ctx, shell);

        Card controls = new Card(new BorderLayout(0, 12));
        controls.add(Card.title("Many students, few seats"), BorderLayout.NORTH);
        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        students.setPreferredSize(new Dimension(90, 34));
        seats.setPreferredSize(new Dimension(90, 34));
        GridBagConstraints c = new GridBagConstraints();
        c.anchor = GridBagConstraints.WEST;
        c.insets = new Insets(0, 0, 6, 10);
        c.gridy = 0;
        c.gridx = 0;
        form.add(Theme.label("Students (threads)", Font.BOLD, 12f, Theme.MUTED), c);
        c.gridx = 1;
        form.add(Theme.label("Seats", Font.BOLD, 12f, Theme.MUTED), c);
        c.gridy = 1;
        c.gridx = 0;
        form.add(students, c);
        c.gridx = 1;
        form.add(seats, c);
        c.gridx = 2;
        c.insets = new Insets(0, 14, 6, 0);
        form.add(run, c);
        c.gridx = 3;
        c.weightx = 1;
        c.insets = new Insets(0, 20, 6, 0);
        form.add(result, c);
        controls.add(form, BorderLayout.CENTER);
        add(controls, BorderLayout.NORTH);

        output.setEditable(false);
        output.setFont(Theme.mono(13f));
        output.setForeground(Theme.TEXT);
        output.setBorder(BorderFactory.createEmptyBorder(14, 16, 14, 16));
        output.setText("Press \"Run demo\" to start the threads.");
        Card outputCard = new Card(new BorderLayout(0, 8));
        outputCard.add(Card.title("Console output of ConcurrencyDemo.run()"), BorderLayout.NORTH);
        JScrollPane scroll = new JScrollPane(output);
        scroll.setBorder(BorderFactory.createLineBorder(Theme.LINE));
        outputCard.add(scroll, BorderLayout.CENTER);

        Card notes = new Card(new BorderLayout(0, 8));
        notes.add(Card.title("What to explain"), BorderLayout.NORTH);
        JTextArea points = new JTextArea(
                "Each student is a Thread running a RegistrationTask (implements Runnable).\n\n"
                + "Event.register() is synchronized, so checking for a free seat and taking it "
                + "happen as one step. Only as many threads succeed as there are seats.\n\n"
                + "The main thread holds the event's lock while it starts the threads, so you can "
                + "see isAlive() is true, and join() makes it wait until all of them finish.\n\n"
                + "The first thread gets MAX_PRIORITY, but priority is only a hint: it does not "
                + "decide who gets a seat.\n\n"
                + "This window itself uses SwingWorker threads for every backend call, and the "
                + "NotificationDispatcher thread delivers your notifications in the background.");
        points.setEditable(false);
        points.setOpaque(false);
        points.setLineWrap(true);
        points.setWrapStyleWord(true);
        points.setFont(Theme.font(Font.PLAIN, 13f));
        points.setForeground(Theme.TEXT);
        notes.add(points, BorderLayout.CENTER);
        notes.setPreferredSize(new Dimension(340, 100));

        JPanel row = new JPanel(new BorderLayout(16, 0));
        row.setOpaque(false);
        row.setBorder(BorderFactory.createEmptyBorder(16, 0, 0, 0));
        row.add(outputCard, BorderLayout.CENTER);
        row.add(notes, BorderLayout.EAST);
        add(row, BorderLayout.CENTER);

        run.addActionListener(e -> runDemo());
    }

    @Override
    public String title() {
        return "Concurrency Demo";
    }

    @Override
    public String subtitle() {
        return "Threads, synchronization and seat limits, live";
    }

    @Override
    public void refresh() {
        // nothing to load: the demo runs only when the button is pressed
    }

    private void runDemo() {
        int studentCount = (Integer) students.getValue();
        int seatCount = (Integer) seats.getValue();
        run.setEnabled(false);
        result.setText("Running...");
        result.setForeground(Theme.MUTED);
        new SwingWorker<String, Void>() {
            @Override
            protected String doInBackground() {
                // ConcurrencyDemo prints to System.out, so capture that while it runs
                PrintStream original = System.out;
                ByteArrayOutputStream captured = new ByteArrayOutputStream();
                try (PrintStream temporary = new PrintStream(captured, true, StandardCharsets.UTF_8)) {
                    System.setOut(temporary);
                    ConcurrencyDemo.run(studentCount, seatCount);
                } finally {
                    System.setOut(original);
                }
                return new String(captured.toByteArray(), StandardCharsets.UTF_8);
            }

            @Override
            protected void done() {
                try {
                    String text = get();
                    output.setText(text);
                    output.setCaretPosition(0);
                    int at = text.lastIndexOf("Seats filled:");
                    result.setText(at < 0 ? "Finished" : text.substring(at).trim());
                    result.setForeground(Theme.SUCCESS);
                } catch (Exception e) {
                    Messages.error(ConcurrencyDemoPage.this, e.getCause() == null ? e : e.getCause());
                    result.setText(" ");
                }
                run.setEnabled(true);
            }
        }.execute();
    }
}
