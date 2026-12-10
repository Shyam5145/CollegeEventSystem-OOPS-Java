package models;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import exceptions.DuplicateRegistrationException;
import exceptions.EventFullException;

@DisplayName("Event: seats, waiting list, ratings, thread safety")
class EventTest {
    private Event event;

    @BeforeEach
    void setUp() {
        event = new Event("E001", "Code Sprint", "K001", EventCategory.TECHNICAL,
                LocalDate.now().plusDays(5), "Lab 3", 2, 0);
    }

    @Test
    @DisplayName("registers students until the event is full")
    void fillsUp() throws Exception {
        event.register("S001");
        event.register("S002");
        assertEquals(2, event.getRegisteredCount());
        assertThrows(EventFullException.class, () -> event.register("S003"));
    }

    @Test
    @DisplayName("refuses the same student twice")
    void duplicate() throws Exception {
        event.register("S001");
        assertThrows(DuplicateRegistrationException.class, () -> event.register("S001"));
    }

    @Test
    @DisplayName("waiting list is first come, first served")
    void waitlistOrder() throws Exception {
        event.register("S001");
        event.register("S002");
        assertEquals(1, event.joinWaitlist("S003"));
        assertEquals(2, event.joinWaitlist("S004"));
        assertNull(event.promoteNext());              // still full
        assertTrue(event.cancel("S001"));
        assertEquals("S003", event.promoteNext());    // first in the queue gets the seat
        assertEquals(java.util.Collections.singletonList("S004"), event.getWaitlistIds());
    }

    @Test
    @DisplayName("average rating uses decimal division, and each student rates once")
    void ratings() throws Exception {
        assertEquals(0.0f, event.averageRating());
        event.addRating("S001", 4);
        event.addRating("S002", 5);
        assertEquals(4.5f, event.averageRating(), 0.001);
        assertThrows(DuplicateRegistrationException.class, () -> event.addRating("S001", 1));
    }

    @Test
    @DisplayName("10 threads racing for 3 seats: exactly 3 succeed (synchronized)")
    void concurrentRegistration() throws Exception {
        Event small = new Event("E002", "Quiz", "K001", EventCategory.TECHNICAL,
                LocalDate.now().plusDays(5), "Room 1", 3, 0);
        AtomicInteger success = new AtomicInteger();
        List<Thread> threads = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
            String id = String.format("S%03d", i);
            threads.add(new Thread(() -> {
                try {
                    small.register(id);
                    success.incrementAndGet();
                } catch (Exception ignored) {
                    // full: expected for 7 of the 10 threads
                }
            }));
        }
        threads.forEach(Thread::start);
        for (Thread t : threads) {
            t.join();
        }
        assertEquals(3, success.get());
        assertEquals(3, small.getRegisteredCount());
    }

    @Test
    @DisplayName("an event dated yesterday is in the past")
    void past() {
        Event old = new Event("E003", "Old", "K001", EventCategory.SPORTS,
                LocalDate.now().minusDays(1), "Ground", 10, 0);
        assertTrue(old.isPast());
        assertFalse(event.isPast());
    }
}
