package db;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Set;

/**
 * Data Access Object: the CRUD operations of one table.
 * Generic interface with two type parameters: T is the model class, K is its key type.
 * Every method takes the Connection so several DAOs can share one transaction.
 */
public interface Dao<T, K> {
    void insert(Connection c, T item) throws SQLException;          // Create

    List<T> findAll(Connection c) throws SQLException;              // Read

    void update(Connection c, T item) throws SQLException;          // Update

    void delete(Connection c, K key) throws SQLException;           // Delete

    /** Keys of all rows now in the table. */
    Set<K> findKeys(Connection c) throws SQLException;

    /** The key of a model object. */
    K keyOf(T item);

    /** Default method: UPDATE the row if it is already in the table, else INSERT it. */
    default void save(Connection c, T item, Set<K> existingKeys) throws SQLException {
        if (existingKeys.contains(keyOf(item))) {
            update(c, item);
        } else {
            insert(c, item);
        }
    }
}
