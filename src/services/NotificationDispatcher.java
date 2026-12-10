package services;

import java.util.LinkedList;
import java.util.Queue;

import interfaces.Notifiable;
import utilities.Pair;

/** A thread created by extending Thread. It delivers queued notifications. */
public final class NotificationDispatcher extends Thread {
    private final Queue<Pair<Notifiable, Pair<String, String>>> queue = new LinkedList<>();
    private boolean running = true;
    private int pending = 0;

    public NotificationDispatcher() {
        super("notification-thread");
        setPriority(Thread.MIN_PRIORITY);   // background work
        setDaemon(true);
    }

    public synchronized void send(Notifiable receiver, String sender, String message) {
        queue.offer(new Pair<>(receiver, new Pair<>(sender, message)));
        pending++;
        notifyAll();                        // wake the waiting thread
    }

    @Override
    public void run() {
        while (true) {
            Pair<Notifiable, Pair<String, String>> next;
            synchronized (this) {
                while (queue.isEmpty() && running) {
                    try {
                        wait();
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        return;
                    }
                }
                if (queue.isEmpty()) {
                    return;                 // shut down and nothing left to send
                }
                next = queue.poll();
            }
            next.getFirst().receiveFrom(next.getSecond().getFirst(), next.getSecond().getSecond());
            synchronized (this) {
                pending--;
                notifyAll();
            }
        }
    }

    /** Blocks until everything queued so far has been delivered. */
    public synchronized void flush() {
        while (pending > 0 && isAlive()) {
            try {
                wait(100);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            }
        }
    }

    public void shutdown() {
        synchronized (this) {
            running = false;
            notifyAll();
        }
        try {
            join();                         // main thread waits for this one to finish
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
