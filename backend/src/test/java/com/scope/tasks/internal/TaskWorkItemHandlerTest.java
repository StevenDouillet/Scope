package com.scope.tasks.internal;

import com.scope.workitems.WorkItemNotFoundException;
import com.scope.workitems.WorkItemSnapshot;
import com.scope.workitems.WorkItemType;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
@DisplayName("Handler des tâches")
class TaskWorkItemHandlerTest {

    private static final Instant NOW = Instant.parse("2026-12-14T10:00:00Z");
    private static final UUID OWNER = UUID.randomUUID();

    @Mock
    private TaskRepository repository;

    private TaskWorkItemHandler handler() {
        return new TaskWorkItemHandler(repository, Clock.fixed(NOW, ZoneOffset.UTC));
    }

    private static Task task(String title, TaskStatus status, String deadline) {
        var task = Task.create(OWNER, title, status, false, NOW);
        task.changeDeadline(LocalDate.parse(deadline), NOW);
        return task;
    }

    @Test
    @DisplayName("Prend en charge le type TASK")
    void shouldSupportTaskType() {
        assertThat(handler().getSupportedType()).isEqualTo(WorkItemType.TASK);
    }

    @Nested
    @DisplayName("Échéances ouvertes")
    class OpenDeadlines {

        @Test
        @DisplayName("Exclut les tâches terminées")
        void shouldExcludeDoneTasks() {
            // Given
            var until = LocalDate.parse("2027-01-14");
            given(repository.findByOwnerIdAndDeadlineLessThanEqual(OWNER, until)).willReturn(List.of(
                    task("ouverte", TaskStatus.DOING, "2026-12-20"),
                    task("finie", TaskStatus.DONE, "2026-12-15")));

            // When
            var result = handler().findOpenWithDeadlineUntil(OWNER, until);

            // Then
            assertThat(result).extracting(WorkItemSnapshot::title).containsExactly("ouverte");
            assertThat(result.getFirst().status()).isEqualTo("DOING");
        }
    }

    @Nested
    @DisplayName("Modification de l'échéance")
    class ChangeDeadline {

        @Test
        @DisplayName("Modifie l'échéance d'une tâche de l'utilisateur")
        void shouldChangeOwnTaskDeadline() {
            // Given
            var task = task("a", TaskStatus.TODO, "2026-12-20");
            given(repository.findByIdAndOwnerId(task.getId(), OWNER)).willReturn(Optional.of(task));

            // When
            handler().changeDeadline(OWNER, task.getId(), null);

            // Then
            assertThat(task.getDeadline()).isEmpty();
        }

        @Test
        @DisplayName("Ne trouve pas la tâche d'un autre utilisateur")
        void shouldNotFindOtherUsersTask() {
            // Given
            var id = UUID.randomUUID();
            given(repository.findByIdAndOwnerId(id, OWNER)).willReturn(Optional.empty());

            // When / Then
            assertThatThrownBy(() -> handler().changeDeadline(OWNER, id, LocalDate.parse("2026-12-20")))
                    .isInstanceOf(WorkItemNotFoundException.class);
        }
    }

    @Nested
    @DisplayName("Suppression")
    class Delete {

        @Test
        @DisplayName("Supprime une tâche de l'utilisateur")
        void shouldDeleteOwnTask() {
            // Given
            var task = task("a", TaskStatus.TODO, "2026-12-20");
            given(repository.findByIdAndOwnerId(task.getId(), OWNER)).willReturn(Optional.of(task));

            // When
            handler().delete(OWNER, task.getId());

            // Then
            verify(repository).delete(task);
        }

        @Test
        @DisplayName("Ne supprime rien pour la tâche d'un autre utilisateur")
        void shouldNotDeleteOtherUsersTask() {
            // Given
            var id = UUID.randomUUID();
            given(repository.findByIdAndOwnerId(id, OWNER)).willReturn(Optional.empty());

            // When / Then
            assertThatThrownBy(() -> handler().delete(OWNER, id)).isInstanceOf(WorkItemNotFoundException.class);
            verify(repository, never()).delete(any());
        }
    }
}
