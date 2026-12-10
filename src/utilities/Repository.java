package utilities;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

import interfaces.Identifiable;

/**
 * Generic class: class Name<T> { ... }.
 * One reusable store for users, clubs and events. T must have an ID.
 */
public class Repository<T extends Identifiable> implements Iterable<T> {
    private final List<T> items = new ArrayList<>();       // keeps insertion order
    private final Map<String, T> index = new HashMap<>();  // fast lookup by ID

    public void add(T item) {
        if (index.containsKey(item.getId())) {
            throw new IllegalArgumentException("Duplicate ID " + item.getId());
        }
        items.add(item);
        index.put(item.getId(), item);
    }

    public T find(String id) {
        return index.get(id);
    }

    public void remove(String id) {
        Iterator<T> iterator = items.iterator();
        while (iterator.hasNext()) {
            if (iterator.next().getId().equals(id)) {
                iterator.remove();      // safe removal while traversing
            }
        }
        index.remove(id);
    }

    public List<T> all() {
        return new ArrayList<>(items);
    }

    public int size() {
        return items.size();
    }

    /** Next free ID such as S003: one more than the largest number in use. */
    public String nextId(char prefix) {
        int max = 0;
        for (T item : items) {
            if (item.getId().charAt(0) == prefix) {
                max = Math.max(max, Integer.parseInt(item.getId().substring(1)));
            }
        }
        return String.format("%c%03d", prefix, max + 1);
    }

    @Override
    public Iterator<T> iterator() {
        return items.iterator();
    }
}
