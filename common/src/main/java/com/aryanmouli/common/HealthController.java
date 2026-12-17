package com.aryanmouli.common;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import java.time.Instant;
import java.util.Map;
/** Uniform liveness probe for every service: GET /health. */
@RestController
public class HealthController {
    private final String appName;
    public HealthController(@Value("${spring.application.name:service}") String appName) { this.appName = appName; }
    @GetMapping("/health")
    public Map<String, Object> health() {
        return Map.of("status", "UP", "service", appName, "timestamp", Instant.now().toString());
    }
}
