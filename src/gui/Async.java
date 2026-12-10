package gui;

import java.awt.Component;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;

import javax.swing.SwingWorker;

/**
 * Runs backend work off the Event Dispatch Thread with a SwingWorker and hands the result back
 * on the EDT. All tasks share one lock, so the backend is never used by two threads at once.
 *
 * read():  just reads data.
 * write(): changes data, then flushes the notification thread and saves the files, which is
 *          what the console Dashboard.run() did in its finally block.
 */
public final class Async {
    private Async() {
    }

    /** A unit of backend work. It may throw any of our AppException subclasses. */
    @FunctionalInterface
    public interface Work<T> {
        T call() throws Exception;
    }

    public static <T> void read(AppContext ctx, Component parent, Work<T> work, Consumer<T> ok) {
        run(ctx, parent, false, work, ok, null);
    }

    public static <T> void write(AppContext ctx, Component parent, Work<T> work, Consumer<T> ok) {
        run(ctx, parent, true, work, ok, null);
    }

    public static <T> void write(AppContext ctx, Component parent, Work<T> work, Consumer<T> ok,
                                 Consumer<Throwable> fail) {
        run(ctx, parent, true, work, ok, fail);
    }

    public static <T> void run(AppContext ctx, Component parent, boolean save, Work<T> work,
                               Consumer<T> ok, Consumer<Throwable> fail) {
        new SwingWorker<T, Void>() {
            @Override
            protected T doInBackground() throws Exception {
                synchronized (ctx.lock()) {
                    try {
                        return work.call();
                    } finally {
                        if (save) {
                            ctx.service().flushNotifications();
                            ctx.data().save();
                        }
                    }
                }
            }

            @Override
            protected void done() {                       // runs on the EDT
                try {
                    T result = get();
                    if (ok != null) {
                        ok.accept(result);
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException e) {
                    Throwable cause = e.getCause();
                    if (fail != null) {
                        fail.accept(cause);
                    } else {
                        Messages.error(parent, cause);
                    }
                }
            }
        }.execute();
    }
}
