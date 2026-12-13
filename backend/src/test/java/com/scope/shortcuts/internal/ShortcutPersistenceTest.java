package com.scope.shortcuts.internal;

import java.time.Instant;
import java.util.UUID;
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
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Raccourcis sur un vrai PostgreSQL (ignoré sans Docker). */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Testcontainers(disabledWithoutDocker = true)
@DisplayName("Persistance des raccourcis")
class ShortcutPersistenceTest {

    @Container
    @ServiceConnection
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:18-alpine");

    private static final Instant NOW = Instant.parse("2026-12-14T10:00:00Z");

    @Autowired
    private ShortcutRepository shortcuts;
    @Autowired
    private JdbcTemplate jdbcTemplate;

    private UUID insertUser() {
        var id = UUID.randomUUID();
        jdbcTemplate.update("""
                INSERT INTO users (id, google_subject, email, created_at, updated_at)
                VALUES (?, ?, ?, now(), now())""", id, id.toString(), id + "@example.com");
        return id;
    }

    @Nested
    @DisplayName("Lecture")
    class Read {

        @Test
        @DisplayName("Renvoie les raccourcis de l'utilisateur dans l'ordre")
        void shouldReturnOwnShortcutsInOrder() {
            // Given
            var owner = insertUser();
            var other = insertUser();
            shortcuts.save(Shortcut.create(owner, "Drive", "drive.google.com", 1, NOW));
            shortcuts.save(Shortcut.create(owner, "Gmail", "mail.google.com", 0, NOW));
            shortcuts.save(Shortcut.create(other, "Autre", "example.com", 0, NOW));
            shortcuts.flush();

            // When / Then
            assertThat(shortcuts.findByOwnerIdOrderByPosition(owner)).extracting(Shortcut::getName)
                    .containsExactly("Gmail", "Drive");
        }
    }

    @Nested
    @DisplayName("Contraintes")
    class Constraints {

        @Test
        @DisplayName("La base refuse une adresse qui n'est pas http(s)")
        void shouldRejectNonHttpUrl() {
            var owner = insertUser();

            assertThatThrownBy(() -> jdbcTemplate.update("""
                    INSERT INTO shortcuts (id, owner_id, name, url, position, created_at)
                    VALUES (?, ?, 'x', 'javascript://alert(1)', 0, now())""", UUID.randomUUID(), owner))
                    .hasMessageContaining("ck_shortcuts_url");
        }
    }
}
