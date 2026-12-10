package main;

import java.util.NoSuchElementException;

import db.DatabaseManager;
import exceptions.AppException;
import exceptions.DataFileException;
import exceptions.InvalidLoginException;
import models.Administrator;
import models.ClubCoordinator;
import models.Student;
import models.User;
import services.CampusService;
import services.ConcurrencyDemo;
import services.DataManager;
import services.JdbcDataManager;
import services.NotificationDispatcher;
import utilities.ConsoleInput;
import utilities.FileStore;

/**
 * Entry point. Command-line arguments:
 *   --demo          run the multithreading demo and exit
 *   --data FOLDER   keep data files in FOLDER (default: data)
 */
public class Main {
    public static void main(String[] args) {
        String folder = "data";
        for (int i = 0; i < args.length; i++) {
            if (args[i].equals("--demo")) {
                ConcurrencyDemo.run(10, 3);
                return;
            } else if (args[i].equals("--data") && i + 1 < args.length) {
                folder = args[++i];
            } else {
                System.out.println("Usage: java -cp out main.Main [--demo] [--data FOLDER]");
                return;
            }
        }

        NotificationDispatcher dispatcher = new NotificationDispatcher();
        dispatcher.start();
        CampusService service = new CampusService(dispatcher);
        try {
            DataManager data = new JdbcDataManager(new FileStore(folder), service);   // JDBC + SQLite
            DatabaseManager.init(folder);       // JDBC: open college.db, create tables
            data.load();
            home(service, data, new ConsoleInput());
        } catch (AppException e) {
            System.out.println("Cannot start: " + e.getMessage());
        } catch (NoSuchElementException e) {
            System.out.println("\nInput closed.");
        } finally {
            dispatcher.shutdown();
            DatabaseManager.closeConnection();
            System.out.println("Goodbye!");
        }
    }

    private static void home(CampusService service, DataManager data, ConsoleInput in)
            throws DataFileException {
        while (true) {
            System.out.println("\n=== College Event & Club Management System ===");
            System.out.println("1. Login\n2. Student sign up\n0. Exit");
            int choice = in.number("Choice", 0, 2);
            if (choice == 0) {
                data.save();
                return;
            }
            try {
                if (choice == 1) {
                    User user = service.login(in.required("User ID or email"),
                            in.required("Password"));
                    // dynamic method dispatch: run() calls the subclass's menu and handle
                    Dashboard dashboard = dashboardFor(user, service, data, in);
                    try {
                        dashboard.run();
                    } finally {
                        service.clearUndoHistory();
                    }
                } else {
                    Student student = service.registerStudent(in.required("Full name"),
                            in.required("Email"), in.required("Password (6+ characters)"),
                            in.number("Year", 1, 4), in.required("Section letter").charAt(0));
                    data.save();
                    System.out.println("Account created. Your ID is " + student.getId());
                }
            } catch (InvalidLoginException e) {
                System.out.println(e.getMessage());
            } catch (AppException e) {
                System.out.println("Error: " + e.getMessage());
            }
        }
    }

    private static Dashboard dashboardFor(User user, CampusService service, DataManager data,
                                          ConsoleInput in) {
        switch (user.getRole()) {
            case ADMIN:
                return new AdminDashboard((Administrator) user, service, data, in);
            case COORDINATOR:
                return new CoordinatorDashboard((ClubCoordinator) user, service, data, in);
            default:
                return new StudentDashboard((Student) user, service, data, in);
        }
    }
}
