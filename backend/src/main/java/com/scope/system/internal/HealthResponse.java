package com.scope.system.internal;

/**
 * État de disponibilité renvoyé par {@code GET /api/v1/health}.
 *
 * @param status {@code UP} ou {@code DOWN}
 * @param database {@code UP} ou {@code DOWN} selon que PostgreSQL répond
 */
record HealthResponse(String status, String database) {

    static HealthResponse up() {
        return new HealthResponse("UP", "UP");
    }

    static HealthResponse down() {
        return new HealthResponse("DOWN", "DOWN");
    }
}
