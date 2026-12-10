package utilities;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.NoSuchElementException;
import java.util.Scanner;

/** Keyboard input that re-asks until the value has the right type. */
public class ConsoleInput {
    private final Scanner scanner = new Scanner(System.in);

    public String text(String prompt) {
        System.out.print(prompt + ": ");
        if (!scanner.hasNextLine()) {
            throw new NoSuchElementException("Input closed");
        }
        return scanner.nextLine().trim();
    }

    public String required(String prompt) {
        String value = text(prompt);
        while (value.isEmpty()) {
            value = text(prompt + " (cannot be empty)");
        }
        return value;
    }

    /** IDs are compared in upper case, so "e001" works too. */
    public String id(String prompt) {
        return required(prompt).toUpperCase();
    }

    public int number(String prompt, int min, int max) {
        while (true) {
            try {
                int value = Integer.parseInt(text(prompt + " (" + min + "-" + max + ")"));
                if (value >= min && value <= max) {
                    return value;
                }
                System.out.println("Out of range.");
            } catch (NumberFormatException e) {
                System.out.println("Please enter a whole number.");
            }
        }
    }

    public double amount(String prompt) {
        while (true) {
            try {
                Double value = Double.valueOf(text(prompt));   // wrapper object
                if (value >= 0 && !value.isInfinite() && !value.isNaN()) {
                    return value;                              // auto-unboxing
                }
                System.out.println("Enter zero or a positive amount.");
            } catch (NumberFormatException e) {
                System.out.println("Please enter a number.");
            }
        }
    }

    public LocalDate date(String prompt) {
        while (true) {
            try {
                return LocalDate.parse(text(prompt + " (YYYY-MM-DD)"));
            } catch (DateTimeParseException e) {
                System.out.println("Use the format YYYY-MM-DD, for example 2027-01-15.");
            }
        }
    }
}
