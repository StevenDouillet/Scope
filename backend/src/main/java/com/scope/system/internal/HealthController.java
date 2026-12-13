package com.scope.system.internal;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Vérification minimale de disponibilité, utilisée par Docker et Caddy.
 *
 * <p>Volontairement simple (pas d'Actuator ni de métriques, cf. cahier des charges
 * §20) : l'API est « UP » si elle répond et si la base PostgreSQL accepte une
 * requête triviale.</p>
 */
@RestController
@RequestMapping("/api/v1/health")
@Tag(name = "Système", description = "Disponibilité de l'API")
class HealthController {

    private static final Logger LOG = LoggerFactory.getLogger(HealthController.class);

    private final JdbcTemplate jdbcTemplate;

    HealthController(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    /**
     * Indique si l'API et sa base de données sont disponibles.
     *
     * @return 200 et {@code UP} si tout répond, 503 et {@code DOWN} si la base est injoignable
     */
    @GetMapping
    @Operation(summary = "État de l'API", description = "Retourne UP si l'API et PostgreSQL répondent, DOWN (503) sinon.")
    ResponseEntity<HealthResponse> health() {
        try {
            jdbcTemplate.queryForObject("SELECT 1", Integer.class);
            return ResponseEntity.ok(HealthResponse.up());
        } catch (DataAccessException ex) {
            LOG.warn("Base de données injoignable : {}", ex.getMostSpecificCause().getMessage());
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(HealthResponse.down());
        }
    }
}
