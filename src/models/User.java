package models;

import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;

import interfaces.Identifiable;
import interfaces.Notifiable;

/** Abstract superclass of every account. It cannot be instantiated directly. */
public abstract class User implements Identifiable, Notifiable {
    private static final int INBOX_LIMIT = 20;

    private final String id;
    protected String name;              // visible to subclasses
    private final String email;
    private final String passwordHash;
    private final LinkedList<String> inbox = new LinkedList<>();

    protected User(String id, String name, String email, String passwordHash) {
        this.id = id;                   // "this" separates the field from the parameter
        this.name = name;
        this.email = email;
        this.passwordHash = passwordHash;
    }

    /** Each subclass must say what its role is. */
    public abstract Role getRole();

    /** Overridden by subclasses; the JVM picks the version at run time. */
    public String getProfile() {
        return name + " <" + email + ">";
    }

    @Override
    public final String getId() {       // final method: subclasses cannot override it
        return id;
    }

    public String getName() {
        return name;
    }

    public String getEmail() {
        return email;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    // synchronized because the notification thread writes while the main thread reads
    @Override
    public synchronized void receive(String message) {
        inbox.addFirst(message);
        if (inbox.size() > INBOX_LIMIT) {
            inbox.removeLast();
        }
    }

    public synchronized List<String> getInbox() {
        return new ArrayList<>(inbox);  // return a copy so callers cannot change ours
    }

    @Override
    public String toString() {
        return id + "  " + getProfile();
    }
}
