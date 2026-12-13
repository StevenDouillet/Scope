package com.scope.tasks.internal;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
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

/** Tâches sur un vrai PostgreSQL (ignoré sans Docker). */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Testcontainers(disabledWithoutDocker = true)
@DisplayName("Persistance des tâches")
class TaskPersistenceTest {

    @Container
    @ServiceConnection
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:18-alpine");

    private static final Instant NOW = Instant.parse("2026-12-14T10:00:00Z");

    @Autowired
    private TaskRepository tasks;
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
    @DisplayName("Échéances")
    class Deadlines {

        @Test
        @DisplayName("Renvoie les tâches de l'utilisateur dont l'échéance tombe avant la borne")
        void shouldFindTasksDueBeforeBound() {
            // Given
            var owner = insertUser();
            var soon = Task.create(owner, "bientot", TaskStatus.TODO, false, NOW);
            soon.changeDeadline(LocalDate.parse("2026-12-20"), NOW);
            var far = Task.create(owner, "loin", TaskStatus.TODO, false, NOW);
            far.changeDeadline(LocalDate.parse("2027-02-01"), NOW);
            var none = Task.create(owner, "sans", TaskStatus.TODO, true, NOW);
            tasks.saveAllAndFlush(List.of(soon, far, none));

            // When
            var due = tasks.findByOwnerIdAndDeadlineLessThanEqual(owner, LocalDate.parse("2027-01-14"));

            // Then
            assertThat(due).extracting(Task::getTitle).containsExactly("bientot");
        }
    }

    @Nested
    @DisplayName("Contraintes")
    class Constraints {

        @Test
        @DisplayName("Refuse un statut inconnu au niveau de la base")
        void shouldRejectUnknownStatus() {
            // Given
            var owner = insertUser();

            // When / Then
            assertThatThrownBy(() -> jdbcTemplate.update("""
                    INSERT INTO tasks (id, owner_id, title, status, created_at, updated_at)
                    VALUES (gen_random_uuid(), ?, 'a', 'ARCHIVED', now(), now())""", owner))
                    .hasMessageContaining("ck_tasks_status");
        }
    }
}
