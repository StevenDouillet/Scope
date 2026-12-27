package com.scope.projects.internal;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.jdbc.core.JdbcTemplate;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Projets et sous-tâches sur un vrai PostgreSQL (ignoré sans Docker).
 * Le démarrage valide aussi le schéma de toutes les entités ({@code ddl-auto=validate}).
 */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Testcontainers(disabledWithoutDocker = true)
@DisplayName("Persistance des projets")
class ProjectPersistenceTest {

    @Container
    @ServiceConnection
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:18-alpine");

    private static final Instant NOW = Instant.parse("2026-12-14T10:00:00Z");

    @Autowired
    private ProjectRepository projects;
    @Autowired
    private TestEntityManager entityManager;
    @Autowired
    private JdbcTemplate jdbcTemplate;

    private UUID owner;
    private UUID otherOwner;

    private UUID insertUser(String email) {
        var id = UUID.randomUUID();
        jdbcTemplate.update("""
                INSERT INTO users (id, google_subject, email, created_at, updated_at)
                VALUES (?, ?, ?, now(), now())""", id, email, email);
        return id;
    }

    @BeforeEach
    void setUp() {
        owner = insertUser("steven@example.com");
        otherOwner = insertUser("autre@example.com");
    }

    @Nested
    @DisplayName("Sous-tâches")
    class Subtasks {

        @Test
        @DisplayName("Relit le logo et les sous-tâches, dans leur ordre")
        void shouldReloadSubtasksInOrder() {
            // Given
            var project = Project.create(owner, "Site Scope", ProjectStatus.ACTIVE, NOW);
            project.addSubtask("c", NOW);
            project.addSubtask("a", NOW);
            var b = project.addSubtask("b", NOW);
            project.changeLogo("data:image/png;base64,AAAA", NOW);
            project.changeSubtaskStatus(b.getId(), SubtaskStatus.DONE, NOW);
            projects.saveAndFlush(project);
            entityManager.clear();

            // When
            var reloaded = projects.findByIdAndOwnerId(project.getId(), owner).orElseThrow();

            // Then
            assertThat(reloaded.getSubtasks()).extracting(Subtask::getTitle).containsExactly("c", "a", "b");
            assertThat(reloaded.getSubtasks()).extracting(Subtask::getStatus)
                    .containsExactly(SubtaskStatus.TODO, SubtaskStatus.TODO, SubtaskStatus.DONE);
            assertThat(reloaded.getLogo()).contains("data:image/png;base64,AAAA");
        }

        @Test
        @DisplayName("Supprime les sous-tâches avec le projet")
        void shouldDeleteSubtasksWithProject() {
            // Given
            var project = Project.create(owner, "Site Scope", ProjectStatus.IDEA, NOW);
            project.addSubtask("a", NOW);
            // save renvoie l'instance gérée (merge : l'identifiant est attribué à la création).
            var saved = projects.saveAndFlush(project);

            // When
            projects.delete(saved);
            projects.flush();

            // Then
            assertThat(jdbcTemplate.queryForObject("SELECT count(*) FROM project_subtasks", Integer.class)).isZero();
        }
    }

    @Nested
    @DisplayName("Isolation par utilisateur")
    class Isolation {

        @Test
        @DisplayName("Ne renvoie jamais les projets d'un autre utilisateur")
        void shouldNeverReturnOtherUsersProjects() {
            // Given
            var mine = Project.create(owner, "Mien", ProjectStatus.ACTIVE, NOW);
            mine.changeDeadline(LocalDate.parse("2026-12-20"), NOW);
            var theirs = Project.create(otherOwner, "Autre", ProjectStatus.ACTIVE, NOW);
            theirs.changeDeadline(LocalDate.parse("2026-12-20"), NOW);
            projects.saveAllAndFlush(java.util.List.of(mine, theirs));

            // When / Then
            assertThat(projects.findByOwnerId(owner)).extracting(Project::getTitle).containsExactly("Mien");
            assertThat(projects.findByIdAndOwnerId(theirs.getId(), owner)).isEmpty();
            assertThat(projects.findByOwnerIdAndDeadlineLessThanEqual(owner, LocalDate.parse("2026-12-31")))
                    .extracting(Project::getTitle).containsExactly("Mien");
        }
    }
}
