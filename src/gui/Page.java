package gui;

import java.awt.BorderLayout;
import java.awt.Window;
import java.util.function.Consumer;

import javax.swing.SwingUtilities;

import models.User;
import services.CampusService;

/** One screen of the application. AppShell creates the pages and shows one at a time. */
public abstract class Page extends javax.swing.JPanel {
    private static final long serialVersionUID = 1L;

    protected final AppContext ctx;
    protected final AppShell shell;

    protected Page(AppContext ctx, AppShell shell) {
        super(new BorderLayout());
        this.ctx = ctx;
        this.shell = shell;
        setOpaque(false);
    }

    /** Heading shown in the top bar. */
    public abstract String title();

    public String subtitle() {
        return "";
    }

    /** Reloads the data from the backend. Called every time the page is shown. */
    public abstract void refresh();

    /** Lets another page pass a value, such as an event ID to preselect. */
    public void onNavigate(Object argument) {
    }

    protected User user() {
        return ctx.user();
    }

    protected CampusService service() {
        return ctx.service();
    }

    protected Window window() {
        return SwingUtilities.getWindowAncestor(this);
    }

    protected void ok(String message) {
        shell.toast(message, true);
    }

    protected <T> void read(Async.Work<T> work, Consumer<T> ok) {
        Async.read(ctx, this, work, ok);
    }

    protected <T> void write(Async.Work<T> work, Consumer<T> ok) {
        Async.write(ctx, this, work, ok);
    }
}
