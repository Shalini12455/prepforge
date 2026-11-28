package com.prepforge.dsa;

import com.prepforge.common.Values;
import java.io.IOException;
import java.io.InputStream;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

/** Problems ship with the app in problems.json, so they cost no database reads. */
@Component
public class ProblemBank {
    private final Map<String, Map<String, Object>> byId = new LinkedHashMap<>();

    public ProblemBank() throws IOException {
        try (InputStream in = new ClassPathResource("problems.json").getInputStream()) {
            for (Object item : JsonMapper.builder().build().readValue(in, List.class)) {
                Map<String, Object> problem = Values.asMap(item);
                byId.put(Values.asString(problem.get("id")), problem);
            }
        }
    }

    public List<Map<String, Object>> all() {
        return List.copyOf(byId.values());
    }

    public Optional<Map<String, Object>> find(String id) {
        return Optional.ofNullable(byId.get(id));
    }
}
