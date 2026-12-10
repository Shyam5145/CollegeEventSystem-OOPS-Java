package gui;

import java.awt.CardLayout;
import java.awt.Dimension;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;

import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.SwingWorker;

import models.User;

/** The one window. It switches between the login screen and the application shell. */
public class MainFrame extends JFrame {
    private static final long serialVersionUID = 1L;
    private static final String LOGIN = "login";
    private static final String APP = "app";

    private final AppContext ctx;
    private final CardLayout cards = new CardLayout();
    private final JPanel root = new JPanel(cards);
    private LoginPanel login;
    private AppShell shell;

    public MainFrame(AppContext ctx) {
        super("College Event & Club Management System");
        this.ctx = ctx;
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        setMinimumSize(new Dimension(1100, 700));
        setSize(1320, 820);
        setLocationRelativeTo(null);
        setContentPane(root);
        showLogin();
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                exit();
            }
        });
    }

    private void showLogin() {
        if (login != null) {
            root.remove(login);
        }
        login = new LoginPanel(ctx, this::onLogin);
        root.add(login, LOGIN);
        cards.show(root, LOGIN);
        root.revalidate();
        getRootPane().setDefaultButton(login.defaultButton());
    }

    private void onLogin(User user) {
        ctx.setUser(user);
        if (shell != null) {
            root.remove(shell);
        }
        shell = new AppShell(ctx, this::logout);
        root.add(shell, APP);
        cards.show(root, APP);
        getRootPane().setDefaultButton(null);
        root.revalidate();
        shell.start();
    }

    /** Like the console: the undo history belongs to one login session. */
    private void logout() {
        shell.stop();
        Async.write(ctx, this, () -> {
            ctx.service().clearUndoHistory();
            return null;
        }, v -> {
            ctx.setUser(null);
            showLogin();
        });
    }

    /** Saves everything, stops the notification thread, then closes the window. */
    private void exit() {
        if (shell != null) {
            shell.stop();
        }
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() throws Exception {
                synchronized (ctx.lock()) {
                    ctx.service().flushNotifications();
                    ctx.data().save();
                }
                ctx.dispatcher().shutdown();
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                } catch (Exception e) {
                    // keep the window open so the user does not lose data silently
                    Messages.error(MainFrame.this, e.getCause() == null ? e : e.getCause());
                    return;
                }
                dispose();
                System.exit(0);
            }
        }.execute();
    }
}
