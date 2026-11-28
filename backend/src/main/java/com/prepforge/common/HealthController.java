package com.prepforge.common;

import com.prepforge.ai.GeminiClient;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class HealthController {
    private final GeminiClient ai;

    public HealthController(GeminiClient ai) {
        this.ai = ai;
    }

    @GetMapping("/api/health")
    Map<String, Object> health() {
        return Map.of("status", "ok", "ai", ai.enabled());
    }
}
