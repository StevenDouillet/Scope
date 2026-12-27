package com.scope.projects.internal;

import java.time.Instant;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

@DisplayName("Projet")
class ProjectTest {

    private static final Instant NOW = Instant.parse("2026-12-14T10:00:00Z");

    private final Project project = Project.create(UUID.randomUUID(), "Site Scope", ProjectStatus.ACTIVE, NOW);

    @Nested
    @DisplayName("Progression")
    class ProgressTests {

        @Test
        @DisplayName("Vaut 0 % sans sous-tâche")
        void shouldBeZeroWithoutSubtasks() {
            assertThat(project.progress()).isEqualTo(new Progress(0, 0, 0));
        }

        @Test
        @DisplayName("Ne compte pas une sous-tâche en cours comme terminée")
        void shouldNotCountActiveSubtasks() {
            // Given
            var step = project.addSubtask("Design", NOW);

            // When
            project.changeSubtaskStatus(step.getId(), SubtaskStatus.ACTIVE, NOW);

            // Then
            assertThat(project.progress()).isEqualTo(new Progress(0, 1, 0));
        }

        @Test
        @DisplayName("Compte les sous-tâches terminées")
        void shouldCountDoneSubtasks() {
            // Given
            var first = project.addSubtask("Revoir le design", NOW);
            project.addSubtask("Synchro avec sso google", NOW);
            project.addSubtask("Visu application apple", NOW);
            project.addSubtask("Système de checklist", NOW);

            // When
            project.changeSubtaskStatus(first.getId(), SubtaskStatus.DONE, NOW);

            // Then
            assertThat(project.progress()).isEqualTo(new Progress(1, 4, 25));
        }
    }

    @Nested
    @DisplayName("Sous-tâches")
    class Subtasks {

        @Test
        @DisplayName("Ajoute en fin de liste et renumérote après suppression")
        void shouldKeepPositionsContiguous() {
            // Given
            var a = project.addSubtask("a", NOW);
            project.addSubtask("b", NOW);
            project.addSubtask("c", NOW);

            // When
            project.removeSubtask(a.getId(), NOW.plusSeconds(1));

            // Then
            assertThat(project.getSubtasks()).extracting(Subtask::getTitle).containsExactly("b", "c");
            assertThat(project.getSubtasks()).extracting(Subtask::getPosition).containsExactly(0, 1);
            assertThat(project.getUpdatedAt()).isEqualTo(NOW.plusSeconds(1));
        }

        @Test
        @DisplayName("Renomme une sous-tâche en nettoyant le texte")
        void shouldRenameSubtask() {
            // Given
            var subtask = project.addSubtask("a", NOW);

            // When
            project.renameSubtask(subtask.getId(), "  b  ", NOW);

            // Then
            assertThat(project.getSubtasks().getFirst().getTitle()).isEqualTo("b");
        }

        @Test
        @DisplayName("Signale une sous-tâche inconnue")
        void shouldRejectUnknownSubtask() {
            assertThatThrownBy(() -> project.changeSubtaskStatus(UUID.randomUUID(), SubtaskStatus.DONE, NOW))
                    .isInstanceOf(NoSuchElementException.class);
        }
    }

    @Nested
    @DisplayName("Clôture")
    class Closing {

        @Test
        @DisplayName("Seul un projet fini est clos")
        void shouldBeClosedOnlyWhenDone() {
            assertThat(project.isClosed()).isFalse();
            project.changeStatus(ProjectStatus.PAUSED, NOW);
            assertThat(project.isClosed()).isFalse();
            project.changeStatus(ProjectStatus.DONE, NOW);
            assertThat(project.isClosed()).isTrue();
        }
    }

    @Nested
    @DisplayName("Remplacement des sous-tâches")
    class ReplaceSubtasks {

        @Test
        @DisplayName("Met à jour les connues, crée les nouvelles, supprime les absentes, dans l'ordre envoyé")
        void shouldReconcileWithDrafts() {
            // Given
            var keep = project.addSubtask("Revoir le design", NOW);
            project.addSubtask("Supprimée", NOW);

            // When
            project.replaceSubtasks(List.of(
                    new SubtaskDraft(null, "Nouvelle", SubtaskStatus.ACTIVE),
                    new SubtaskDraft(keep.getId(), "Revoir le design v2", SubtaskStatus.DONE)), NOW.plusSeconds(5));

            // Then
            assertThat(project.getSubtasks())
                    .extracting(Subtask::getTitle, Subtask::getStatus, Subtask::getPosition)
                    .containsExactly(tuple("Nouvelle", SubtaskStatus.ACTIVE, 0),
                            tuple("Revoir le design v2", SubtaskStatus.DONE, 1));
            assertThat(project.getSubtasks().get(1).getId()).isEqualTo(keep.getId());
            assertThat(project.getUpdatedAt()).isEqualTo(NOW.plusSeconds(5));
        }

        @Test
        @DisplayName("Crée une sous-tâche si l'identifiant envoyé est inconnu du projet")
        void shouldCreateWhenIdUnknown() {
            // Given
            var foreignId = UUID.randomUUID();

            // When
            project.replaceSubtasks(List.of(new SubtaskDraft(foreignId, "a", SubtaskStatus.TODO)), NOW);

            // Then
            assertThat(project.getSubtasks()).singleElement()
                    .satisfies(subtask -> assertThat(subtask.getId()).isNotEqualTo(foreignId));
        }

        @Test
        @DisplayName("Refuse un libellé vide")
        void shouldRejectBlankTitle() {
            assertThatThrownBy(() -> project.replaceSubtasks(List.of(new SubtaskDraft(null, " ", SubtaskStatus.TODO)), NOW))
                    .isInstanceOf(IllegalArgumentException.class);
        }
    }
}
