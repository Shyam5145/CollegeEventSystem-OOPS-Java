package interfaces;

import exceptions.DuplicateRegistrationException;
import exceptions.EventFullException;

/** Anything with limited seats that students can register for. */
public interface Registrable {
    void register(String studentId) throws EventFullException, DuplicateRegistrationException;

    boolean cancel(String studentId);

    int getCapacity();

    int getRegisteredCount();

    default int seatsLeft() {
        return getCapacity() - getRegisteredCount();
    }

    default boolean isFull() {
        return seatsLeft() <= 0;
    }
}
