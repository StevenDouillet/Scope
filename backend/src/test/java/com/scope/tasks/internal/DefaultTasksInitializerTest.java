package com.scope.tasks.internal;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
@DisplayName("Tâches d'exemple")
class DefaultTasksInitializerTest {

    @Mock
    private TaskRepository repository;

    @Nested
    @DisplayName("Première connexion")
    class Initialize {

        @Test
        @DisplayName("Crée les deux tâches d'exemple, la prioritaire en premier à l'affichage")
        @SuppressWarnings("unchecked")
        void shouldCreateExampleTasks() {
            // Given
            var userId = UUID.randomUUID();
            var initializer = new DefaultTasksInitializer(repository,
                    Clock.fixed(Instant.parse("2026-12-14T10:00:00Z"), ZoneOffset.UTC));

            // When
            initializer.initialize(userId);

            // Then
            ArgumentCaptor<Iterable<Task>> saved = ArgumentCaptor.forClass(Iterable.class);
            verify(repository).saveAll(saved.capture());
            var tasks = new java.util.ArrayList<Task>();
            saved.getValue().forEach(tasks::add);
            assertThat(tasks).allMatch(task -> task.getOwnerId().equals(userId));
            assertThat(tasks.stream().sorted(TaskService.DISPLAY_ORDER).map(Task::getTitle)).containsExactly(
                    "Clique sur le statut pour passer en cours ou en attente",
                    "Double-clique sur une tâche pour la modifier");
        }
    }
}
