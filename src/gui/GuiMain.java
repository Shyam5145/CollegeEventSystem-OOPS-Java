package gui;

import java.util.Arrays;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;

import db.DatabaseManager;
import exceptions.AppException;
import services.CampusService;
import services.ConcurrencyDemo;
import services.DataManager;
import services.JdbcDataManager;
import services.NotificationDispatcher;
import utilities.FileStore;

/**
 * Entry point of the Swing application. Command-line arguments:
 *   --data FOLDER   keep data files in FOLDER (default: data)
 *   --demo          run the multithreading demo in the console and exit
 *   --console       start the original console menu instead of the window
 */
public final class GuiMain {
    private GuiMain() {
    }

    public static void main(String[] args) {
        String folder = "data";
        for (int i = 0; i < args.length; i++) {
            if (args[i].equals("--demo")) {
                ConcurrencyDemo.run(10, 3);
                return;
            } else if (args[i].equals("--console")) {
                main.Main.main(Arrays.copyOfRange(args, i + 1, args.length));
                return;
            } else if (args[i].equals("--data") && i + 1 < args.length) {
                folder = args[++i];
            } else {
                System.out.println("Usage: java -cp out gui.GuiMain [--data FOLDER] [--console] [--demo]");
                return;
            }
        }

        // the notification thread and the data loading belong to the existing backend
        NotificationDispatcher dispatcher = new NotificationDispatcher();
        dispatcher.start();
        CampusService service = new CampusService(dispatcher);
        DataManager data;
        try {
            data = new JdbcDataManager(new FileStore(folder), service);   // JDBC + SQLite
            DatabaseManager.init(folder);       // JDBC: open college.db, create tables
            data.load();
        } catch (AppException e) {
            dispatcher.shutdown();
            JOptionPane.showMessageDialog(null, "Cannot start: " + e.getMessage(),
                    "Storage problem", JOptionPane.ERROR_MESSAGE);
            return;
        }
        AppContext ctx = new AppContext(service, data, dispatcher);

        // Swing components must be created on the Event Dispatch Thread
        SwingUtilities.invokeLater(() -> {
            Theme.install();
            new MainFrame(ctx).setVisible(true);
        });
    }
}
