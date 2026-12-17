package com.aryanmouli.gateway;
import org.springframework.boot.context.properties.ConfigurationProperties;
import java.util.LinkedHashMap;
import java.util.Map;
/** Route table and rate limit, bound from application.yml under "gateway:". */
@ConfigurationProperties(prefix = "gateway")
public class GatewayProperties {
    /** Path prefix (e.g. /api/auth) to upstream base URL (e.g. http://localhost:8081). */
    private Map<String, String> routes = new LinkedHashMap<>();
    private int rateLimitCapacity = 60;
    private double rateLimitRefillPerSecond = 10;
    public Map<String, String> getRoutes() { return routes; }
    public void setRoutes(Map<String, String> routes) { this.routes = routes; }
    public int getRateLimitCapacity() { return rateLimitCapacity; }
    public void setRateLimitCapacity(int v) { this.rateLimitCapacity = v; }
    public double getRateLimitRefillPerSecond() { return rateLimitRefillPerSecond; }
    public void setRateLimitRefillPerSecond(double v) { this.rateLimitRefillPerSecond = v; }
}
