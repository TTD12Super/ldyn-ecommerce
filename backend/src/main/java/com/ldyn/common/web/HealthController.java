package com.ldyn.common.web;

import java.util.Map;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class HealthController {
    private final JdbcTemplate jdbc;
    public HealthController(JdbcTemplate jdbc) { this.jdbc = jdbc; }
    @GetMapping(value = "/api/v1/health", produces = MediaType.APPLICATION_JSON_VALUE)
    public HealthResponse health() { return new HealthResponse("UP"); }
    @GetMapping(value = "/api/v1/ready", produces = MediaType.APPLICATION_JSON_VALUE)
    public Map<String, String> ready() { jdbc.queryForObject("SELECT 1", Integer.class); return Map.of("status", "READY", "database", "UP"); }
    public record HealthResponse(String status) { }
}
