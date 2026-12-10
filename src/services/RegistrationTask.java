package services;

import exceptions.DuplicateRegistrationException;
import exceptions.EventFullException;
import interfaces.Registrable;

/** A thread job created by implementing Runnable: one student trying to book a seat. */
public class RegistrationTask implements Runnable {
    private final Registrable target;
    private final String studentId;

    public RegistrationTask(Registrable target, String studentId) {
        this.target = target;
        this.studentId = studentId;
    }

    @Override
    public void run() {
        try {
            target.register(studentId);
            System.out.println("  " + studentId + " got a seat");
        } catch (EventFullException e) {
            System.out.println("  " + studentId + " rejected: event full");
        } catch (DuplicateRegistrationException e) {
            System.out.println("  " + studentId + " rejected: already registered");
        }
    }
}
