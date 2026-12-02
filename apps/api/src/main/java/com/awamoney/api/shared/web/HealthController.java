// Public /api/v1/health endpoint verifying API availability and PostgreSQL connectivity.
package com.awamoney.api.shared.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;

/**
 * Lightweight application health endpoint verifying API and PostgreSQL readiness.
 */
@RestController
@RequestMapping(path = "/api/v1/health", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "System", description = "Service health and readiness endpoints")
public class HealthController {

    private final JdbcTemplate jdbcTemplate;

    public HealthController(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @GetMapping
    @Operation(summary = "Check API and database health")
    public HealthResponse health() {
        Integer dbCheck = jdbcTemplate.queryForObject("SELECT 1", Integer.class);
        String dbStatus = Integer.valueOf(1).equals(dbCheck) ? "UP" : "DOWN";
        return new HealthResponse("UP", dbStatus, Instant.now());
    }

    @Schema(description = "Service and database health status")
    public record HealthResponse(
        @Schema(description = "Overall API status", example = "UP", requiredMode = Schema.RequiredMode.REQUIRED)
        String status,
        @Schema(description = "Database connectivity status", example = "UP", requiredMode = Schema.RequiredMode.REQUIRED)
        String database,
        @Schema(description = "UTC timestamp of the health check", requiredMode = Schema.RequiredMode.REQUIRED)
        Instant timestamp
    ) {
    }
}
