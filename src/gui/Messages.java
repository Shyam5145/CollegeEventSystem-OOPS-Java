package gui;

import java.awt.Component;

import javax.swing.JOptionPane;

import exceptions.AppException;
import exceptions.ClubNotFoundException;
import exceptions.DataFileException;
import exceptions.DuplicateRegistrationException;
import exceptions.EventFullException;
import exceptions.InvalidLoginException;
import exceptions.InvalidOperationException;
import exceptions.InvalidStudentException;

/** Turns the backend's custom exceptions into friendly dialogs. */
public final class Messages {
    private Messages() {
    }

    /** Short heading for each exception type (most specific type first). */
    public static String titleFor(Throwable t) {
        if (t instanceof InvalidLoginException) {
            return "Sign-in failed";
        } else if (t instanceof EventFullException) {
            return "Event is full";
        } else if (t instanceof DuplicateRegistrationException) {
            return "Already done";
        } else if (t instanceof InvalidStudentException) {
            return "Check the student details";
        } else if (t instanceof ClubNotFoundException) {
            return "Club not available";
        } else if (t instanceof InvalidOperationException) {
            return "Action not allowed";
        } else if (t instanceof DataFileException) {
            return "Storage problem";
        } else if (t instanceof AppException) {
            return "Something went wrong";
        } else if (t instanceof IllegalArgumentException) {
            return "Invalid input";
        }
        return "Unexpected error";
    }

    public static void error(Component parent, Throwable t) {
        String message = t.getMessage() == null ? t.toString() : t.getMessage();
        if (!(t instanceof AppException) && !(t instanceof IllegalArgumentException)) {
            t.printStackTrace();                       // programming errors: keep the trace
        }
        JOptionPane.showMessageDialog(parent, html(message), titleFor(t), JOptionPane.ERROR_MESSAGE);
    }

    public static void warn(Component parent, String title, String message) {
        JOptionPane.showMessageDialog(parent, html(message), title, JOptionPane.WARNING_MESSAGE);
    }

    public static void info(Component parent, String title, String message) {
        JOptionPane.showMessageDialog(parent, html(message), title, JOptionPane.INFORMATION_MESSAGE);
    }

    /** Yes/No question. Returns true on Yes. */
    public static boolean confirm(Component parent, String title, String message) {
        return JOptionPane.showConfirmDialog(parent, html(message), title,
                JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE) == JOptionPane.YES_OPTION;
    }

    private static String html(String text) {
        String safe = text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                .replace("\n", "<br>");
        return "<html><body style='width:300px'>" + safe + "</body></html>";
    }
}
