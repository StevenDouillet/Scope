package com.scope.persistence;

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

/**
 * Vérifie les migrations Flyway sur un vrai PostgreSQL (Testcontainers).
 *
 * <p>Ignoré automatiquement si Docker n'est pas disponible sur le poste ; il est
 * toujours exécuté en CI, où Docker est présent.</p>
 */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Testcontainers(disabledWithoutDocker = true)
@DisplayName("Migrations de la base de données")
class DatabaseMigrationTest {

    @Container
    @ServiceConnection
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:18-alpine");

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Nested
    @DisplayName("Table users")
    class UsersTable {

        @Test
        @DisplayName("Est créée par Flyway")
        void shouldBeCreatedByFlyway() {
            // When
            var count = jdbcTemplate.queryForObject(
                    "SELECT count(*) FROM information_schema.tables WHERE table_name = 'users'", Integer.class);

            // Then
            assertThat(count).isEqualTo(1);
        }

        @Test
        @DisplayName("Refuse deux utilisateurs avec la même adresse e-mail")
        void shouldEnforceUniqueEmail() {
            // Given
            var insert = """
                    INSERT INTO users (id, google_subject, email, created_at, updated_at)
                    VALUES (gen_random_uuid(), ?, 'steven@example.com', now(), now())""";
            jdbcTemplate.update(insert, "sub-1");

            // When / Then
            assertThatThrownBy(() -> jdbcTemplate.update(insert, "sub-2"))
                    .hasMessageContaining("uk_users_email");
        }

        @Test
        @DisplayName("Crée les utilisateurs en français, sans nom affiché, et refuse une autre langue")
        void shouldDefaultSettingsAndRestrictLanguage() {
            // Given
            jdbcTemplate.update("""
                    INSERT INTO users (id, google_subject, email, created_at, updated_at)
                    VALUES (gen_random_uuid(), 'sub-3', 'reglages@example.com', now(), now())""");

            // When
            var row = jdbcTemplate.queryForMap(
                    "SELECT display_name, language FROM users WHERE google_subject = 'sub-3'");

            // Then
            assertThat(row).containsEntry("language", "fr").containsEntry("display_name", null);
            assertThatThrownBy(() -> jdbcTemplate.update("UPDATE users SET language = 'de' WHERE google_subject = 'sub-3'"))
                    .hasMessageContaining("ck_users_language");
        }
    }
}
