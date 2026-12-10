package services;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import models.Event;
import models.EventCategory;

/** Many students book at once. Uses a throw-away event, so saved data is untouched. */
public final class ConcurrencyDemo {
    private ConcurrencyDemo() {
    }

    public static void run(int students, int seats) {
        Event event = new Event("DEMO", "Hackathon Demo", "COLLEGE", EventCategory.TECHNICAL,
                LocalDate.now(), "Lab 1", seats, 0);
        List<Thread> threads = new ArrayList<>();
        System.out.println(students + " students, " + seats + " seats. Started by thread: "
                + Thread.currentThread().getName());

        for (int i = 1; i <= students; i++) {
            Thread thread = new Thread(new RegistrationTask(event, "T" + i), "student-" + i);
            if (i == 1) {
                thread.setPriority(Thread.MAX_PRIORITY);   // a hint only, not a guarantee
            }
            threads.add(thread);
        }
        // Main holds the event's lock, so the threads start but must wait at register().
        synchronized (event) {
            for (Thread thread : threads) {
                thread.start();
            }
            System.out.println("First thread alive while main holds the lock? "
                    + threads.get(0).isAlive());
        }
        for (Thread thread : threads) {
            try {
                thread.join();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            }
        }
        System.out.println("First thread alive after join? " + threads.get(0).isAlive());
        System.out.println("Seats filled: " + event.getRegisteredCount() + "/" + event.getCapacity());
    }
}
