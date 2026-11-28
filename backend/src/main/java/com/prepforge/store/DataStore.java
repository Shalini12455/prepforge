package com.prepforge.store;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * The only database operations the app needs. Controllers depend on this
 * interface, so Firestore can be swapped for another database.
 */
public interface DataStore {
    Optional<Map<String, Object>> get(String collection, String id);

    /** Creates the document only if the id is free. Returns false if it already exists. */
    boolean create(String collection, String id, Map<String, Object> data);

    /** Creates or replaces a document. */
    void put(String collection, String id, Map<String, Object> data);

    /** All documents where field equals value (single-field query, no composite index needed). */
    List<Map<String, Object>> findBy(String collection, String field, Object value);
}
