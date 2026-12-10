package gui;

import models.User;
import services.CampusService;
import services.DataManager;
import services.NotificationDispatcher;

/**
 * Everything the screens share: the existing backend objects and the logged-in user.
 * The lock makes sure only one background task touches the (non thread-safe) repositories
 * at a time.
 */
public final class AppContext {
    private final CampusService service;
    private final DataManager data;
    private final NotificationDispatcher dispatcher;
    private final Object lock = new Object();
    private volatile User user;

    public AppContext(CampusService service, DataManager data, NotificationDispatcher dispatcher) {
        this.service = service;
        this.data = data;
        this.dispatcher = dispatcher;
    }

    public CampusService service() {
        return service;
    }

    public DataManager data() {
        return data;
    }

    public NotificationDispatcher dispatcher() {
        return dispatcher;
    }

    public Object lock() {
        return lock;
    }

    public User user() {
        return user;
    }

    public void setUser(User user) {
        this.user = user;
    }
}
