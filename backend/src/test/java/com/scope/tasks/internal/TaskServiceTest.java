package com.scope.tasks.internal;

import com.scope.tasks.internal.TaskDtos.CreateTaskRequest;
import com.scope.tasks.internal.TaskDtos.TagResponse;
import com.scope.tasks.internal.TaskDtos.TaskResponse;
import com.scope.tasks.internal.TaskDtos.UpdateTaskRequest;
import com.scope.workitems.TagIndex;
import com.scope.workitems.TagIndexService;
import com.scope.workitems.WorkItemNotFoundException;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("Service des tâches")
class TaskServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-14T10:00:00Z");
    private static final UUID OWNER = UUID.randomUUID();

    @Mock
    private TaskRepository repository;
    @Mock
    private TagIndexService tagIndexService;

    private TaskService service;

    @BeforeEach
    void setUp() {
        service = new TaskService(repository, tagIndexService, Clock.fixed(NOW, ZoneOffset.UTC));
        given(tagIndexService.indexFor(OWNER)).willReturn(TagIndex.build(List.of("TT a", "TT b")));
    }

    private static Task task(String title, TaskStatus status, boolean priority, long ageSeconds) {
        return Task.create(OWNER, title, status, priority, NOW.minusSeconds(ageSeconds));
    }

    @Nested
    @DisplayName("Liste")
    class ListTasks {

        @Test
        @DisplayName("Trie par statut, puis prioritaires, puis les plus récentes")
        void shouldSortLikeExistingApp() {
            // Given
            given(repository.findByOwnerId(OWNER)).willReturn(List.of(
                    task("finie", TaskStatus.DONE, true, 1),
                    task("attente", TaskStatus.WAITING, false, 1),
                    task("vieille", TaskStatus.TODO, false, 100),
                    task("récente", TaskStatus.TODO, false, 1),
                    task("prio", TaskStatus.TODO, true, 200),
                    task("en cours", TaskStatus.DOING, false, 300)));

            // When
            var tasks = service.list(OWNER);

            // Then
            assertThat(tasks).extracting(TaskResponse::title)
                    .containsExactly("en cours", "prio", "récente", "vieille", "attente", "finie");
        }

        @Test
        @DisplayName("Renvoie les étiquettes de chaque tâche")
        void shouldReturnTags() {
            // Given
            given(repository.findByOwnerId(OWNER)).willReturn(List.of(task("Montage pneu tt", TaskStatus.TODO, false, 1)));

            // When
            var tasks = service.list(OWNER);

            // Then
            assertThat(tasks.getFirst().tags()).containsExactly(new TagResponse("tt", "TT"));
        }
    }

    @Nested
    @DisplayName("Création")
    class Create {

        @Test
        @DisplayName("Crée une tâche « À faire » par défaut pour l'utilisateur")
        void shouldCreateTodoTaskForOwner() {
            // Given
            given(repository.save(any(Task.class))).willAnswer(invocation -> invocation.getArgument(0));

            // When
            var created = service.create(OWNER, new CreateTaskRequest("  Planches cuisine ", true, null));

            // Then
            assertThat(created.title()).isEqualTo("Planches cuisine");
            assertThat(created.status()).isEqualTo(TaskStatus.TODO);
            assertThat(created.priority()).isTrue();
            assertThat(created.createdAt()).isEqualTo(NOW);
        }
    }

    @Nested
    @DisplayName("Modification")
    class Update {

        @Test
        @DisplayName("Applique titre, statut, priorité et échéance")
        void shouldApplyAllFields() {
            // Given
            var task = task("a", TaskStatus.TODO, false, 60);
            given(repository.findByIdAndOwnerId(task.getId(), OWNER)).willReturn(Optional.of(task));

            // When
            var updated = service.update(OWNER, task.getId(),
                    new UpdateTaskRequest("TT sondes", TaskStatus.DONE, true, LocalDate.parse("2026-12-20")));

            // Then
            assertThat(updated.title()).isEqualTo("TT sondes");
            assertThat(updated.closed()).isTrue();
            assertThat(updated.priority()).isTrue();
            assertThat(updated.deadline()).isEqualTo(LocalDate.parse("2026-12-20"));
            assertThat(updated.updatedAt()).isEqualTo(NOW);
            assertThat(updated.tags()).extracting(TagResponse::key).containsExactly("tt");
        }

        @Test
        @DisplayName("Retire l'échéance quand elle vaut null")
        void shouldClearDeadline() {
            // Given
            var task = task("a", TaskStatus.TODO, false, 60);
            task.changeDeadline(LocalDate.parse("2026-12-20"), NOW);
            given(repository.findByIdAndOwnerId(task.getId(), OWNER)).willReturn(Optional.of(task));

            // When
            var updated = service.update(OWNER, task.getId(), new UpdateTaskRequest("a", TaskStatus.TODO, false, null));

            // Then
            assertThat(updated.deadline()).isNull();
        }

        @Test
        @DisplayName("Ne trouve pas la tâche d'un autre utilisateur")
        void shouldNotFindOtherUsersTask() {
            // Given
            var id = UUID.randomUUID();
            given(repository.findByIdAndOwnerId(id, OWNER)).willReturn(Optional.empty());

            // When / Then
            assertThatThrownBy(() -> service.update(OWNER, id, new UpdateTaskRequest("a", TaskStatus.TODO, false, null)))
                    .isInstanceOf(WorkItemNotFoundException.class);
        }
    }

    @Nested
    @DisplayName("Suppression")
    class Delete {

        @Test
        @DisplayName("Ne supprime rien pour la tâche d'un autre utilisateur")
        void shouldNotDeleteOtherUsersTask() {
            // Given
            var id = UUID.randomUUID();
            given(repository.findByIdAndOwnerId(id, OWNER)).willReturn(Optional.empty());

            // When / Then
            assertThatThrownBy(() -> service.delete(OWNER, id)).isInstanceOf(WorkItemNotFoundException.class);
            verify(repository, never()).delete(any());
        }
    }
}
