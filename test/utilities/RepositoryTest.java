package utilities;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import models.Student;

@DisplayName("Repository<T> and Pair<K,V>: generic collections")
class RepositoryTest {
    private Repository<Student> repo;

    @BeforeEach
    void setUp() {
        repo = new Repository<>();
        repo.add(new Student("S001", "Asha Rao", "asha@college.edu", "h"));
        repo.add(new Student("S002", "John Mathew", "john@college.edu", "h"));
    }

    @Test
    @DisplayName("finds an item by ID")
    void find() {
        assertEquals("Asha Rao", repo.find("S001").getName());
        assertNull(repo.find("S999"));
    }

    @Test
    @DisplayName("refuses a duplicate ID")
    void duplicate() {
        assertThrows(IllegalArgumentException.class,
                () -> repo.add(new Student("S001", "Copy", "copy@college.edu", "h")));
    }

    @Test
    @DisplayName("removes an item from both the list and the index")
    void remove() {
        repo.remove("S001");
        assertNull(repo.find("S001"));
        assertEquals(1, repo.size());
    }

    @Test
    @DisplayName("next ID is one more than the largest in use")
    void nextId() {
        assertEquals("S003", repo.nextId('S'));
        assertEquals("C001", repo.nextId('C'));
        repo.remove("S001");
        assertEquals("S003", repo.nextId('S'));
    }

    @Test
    @DisplayName("all() returns a copy that is safe to change")
    void allIsCopy() {
        repo.all().clear();
        assertEquals(2, repo.size());
        Student first = repo.all().get(0);
        assertSame(repo.find("S001"), first);
    }

    @Test
    @DisplayName("Pair works as a HashMap key (equals and hashCode)")
    void pairEquality() {
        Pair<String, String> a = new Pair<>("S001", "E001");
        Pair<String, String> b = new Pair<>("S001", "E001");
        assertEquals(a, b);
        assertEquals(a.hashCode(), b.hashCode());
    }
}
