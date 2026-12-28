package com.scope.modules.internal;

import com.scope.modules.AppModule;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.jdbc.core.JdbcTemplate;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import static org.assertj.core.api.Assertions.assertThat;

/** Activation des modules sur un vrai PostgreSQL (ignoré sans Docker). */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Testcontainers(disabledWithoutDocker = true)
@DisplayName("Activation des modules")
class ModuleServiceTest {

    @Container
    @ServiceConnection
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:18-alpine");

    @Autowired
    private ModuleSettingRepository settings;
    @Autowired
    private JdbcTemplate jdbc;

    private ModuleService service;
    private UUID owner;
    private UUID other;

    @BeforeEach
    void setUp() {
        service = new ModuleService(settings, Clock.fixed(Instant.parse("2026-12-14T10:00:00Z"), ZoneOffset.UTC));
        owner = insertUser();
        other = insertUser();
    }

    private UUID insertUser() {
        var id = UUID.randomUUID();
        jdbc.update("""
                INSERT INTO users (id, google_subject, email, created_at, updated_at)
                VALUES (?, ?, ?, now(), now())""", id, id.toString(), id + "@example.com");
        return id;
    }

    @Nested
    @DisplayName("Par utilisateur")
    class PerUser {

        @Test
        @DisplayName("Tous les modules sont activés sans choix enregistré")
        void shouldEnableEverythingByDefault() {
            assertThat(service.enabledFor(owner)).containsExactlyInAnyOrder(AppModule.values());
        }

        @Test
        @DisplayName("Un module désactivé ne l'est que pour son utilisateur, et se réactive")
        void shouldToggleForOwnerOnly() {
            service.change(owner, AppModule.TASKS, false);
            assertThat(service.enabledFor(owner)).doesNotContain(AppModule.TASKS);
            assertThat(service.enabledFor(other)).contains(AppModule.TASKS);

            var states = service.change(owner, AppModule.TASKS, true);
            assertThat(states).hasSize(AppModule.values().length).allMatch(ModuleState::enabled);
        }
    }
}
