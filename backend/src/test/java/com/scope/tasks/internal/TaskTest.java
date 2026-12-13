package com.scope.tasks.internal;

import com.scope.workitems.WorkItemType;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("Tâche")
class TaskTest {

    private static final Instant NOW = Instant.parse("2026-12-14T10:00:00Z");
    private static final UUID OWNER = UUID.randomUUID();

    @Nested
    @DisplayName("Création")
    class Create {

        @Test
        @DisplayName("Nettoie le libellé et date la création")
        void shouldTrimTitleAndStampDates() {
            // When
            var task = Task.create(OWNER, "  TT sondes  ", TaskStatus.TODO, true, NOW);

            // Then
            assertThat(task.getTitle()).isEqualTo("TT sondes");
            assertThat(task.getType()).isEqualTo(WorkItemType.TASK);
            assertThat(task.getOwnerId()).isEqualTo(OWNER);
            assertThat(task.isPriority()).isTrue();
            assertThat(task.getCreatedAt()).isEqualTo(NOW);
            assertThat(task.getUpdatedAt()).isEqualTo(NOW);
            assertThat(task.getDeadline()).isEmpty();
        }

        @Test
        @DisplayName("Refuse un libellé vide")
        void shouldRejectBlankTitle() {
            assertThatThrownBy(() -> Task.create(OWNER, "   ", TaskStatus.TODO, false, NOW))
                    .isInstanceOf(IllegalArgumentException.class);
        }
    }

    @Nested
    @DisplayName("Statut")
    class Status {

        @ParameterizedTest(name = "{0} → {1}")
        @CsvSource({"TODO, DOING", "DOING, WAITING", "WAITING, TODO", "DONE, TODO"})
        @DisplayName("Le badge suit le cycle À faire → En cours → En attente → À faire")
        void shouldCycleBadge(TaskStatus from, TaskStatus expected) {
            assertThat(from.next()).isEqualTo(expected);
        }

        @Test
        @DisplayName("Seule une tâche terminée est close")
        void shouldBeClosedOnlyWhenDone() {
            // Given
            var task = Task.create(OWNER, "a", TaskStatus.WAITING, false, NOW);
            assertThat(task.isClosed()).isFalse();

            // When
            task.changeStatus(TaskStatus.DONE, NOW.plusSeconds(60));

            // Then
            assertThat(task.isClosed()).isTrue();
            assertThat(task.getStatusCode()).isEqualTo("DONE");
            assertThat(task.getUpdatedAt()).isEqualTo(NOW.plusSeconds(60));
        }
    }

    @Nested
    @DisplayName("Échéance")
    class Deadline {

        @Test
        @DisplayName("Pose puis retire l'échéance")
        void shouldSetAndClearDeadline() {
            // Given
            var task = Task.create(OWNER, "a", TaskStatus.TODO, false, NOW);

            // When / Then
            task.changeDeadline(LocalDate.parse("2026-12-20"), NOW);
            assertThat(task.getDeadline()).contains(LocalDate.parse("2026-12-20"));
            task.changeDeadline(null, NOW);
            assertThat(task.getDeadline()).isEmpty();
        }
    }
}
