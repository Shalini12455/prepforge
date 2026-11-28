package com.prepforge.store;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Repository;

/** Local development store. Data disappears when the server stops. */
@Repository
@ConditionalOnProperty(name = "app.store", havingValue = "memory")
public class MemoryDataStore implements DataStore {
    private final Map<String, Map<String, Map<String, Object>>> data = new ConcurrentHashMap<>();

    private Map<String, Map<String, Object>> collection(String name) {
        return data.computeIfAbsent(name, k -> new ConcurrentHashMap<>());
    }

    @Override
    public Optional<Map<String, Object>> get(String collection, String id) {
        return Optional.ofNullable(collection(collection).get(id)).map(LinkedHashMap::new);
    }

    @Override
    public boolean create(String collection, String id, Map<String, Object> doc) {
        return collection(collection).putIfAbsent(id, new LinkedHashMap<>(doc)) == null;
    }

    @Override
    public void put(String collection, String id, Map<String, Object> doc) {
        collection(collection).put(id, new LinkedHashMap<>(doc));
    }

    @Override
    public List<Map<String, Object>> findBy(String collection, String field, Object value) {
        List<Map<String, Object>> found = new ArrayList<>();
        for (Map<String, Object> doc : collection(collection).values()) {
            if (Objects.equals(doc.get(field), value)) {
                found.add(new LinkedHashMap<>(doc));
            }
        }
        return found;
    }
}
