package com.scope.workitems.internal;

import com.scope.workitems.WorkItemType;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import static com.scope.workitems.internal.FakeWorkItemHandler.ALL_ENABLED;
import static com.scope.workitems.internal.FakeWorkItemHandler.withStatus;
import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("Statistiques des éléments")
class WorkItemStatsServiceTest {

    @Nested
    @DisplayName("Décompte")
    class StatsOf {

        @Test
        @DisplayName("Compte par statut, zéros compris, et sépare les éléments ouverts")
        void shouldCountByStatus() {
            // Given
            var service = new WorkItemStatsService(new WorkItemHandlerRegistry(ALL_ENABLED, List.of(
                    new FakeWorkItemHandler(WorkItemType.PROJECT,
                            List.of(withStatus(WorkItemType.PROJECT, "IDEA", false),
                                    withStatus(WorkItemType.PROJECT, "IDEA", false),
                                    withStatus(WorkItemType.PROJECT, "DONE", true)),
                            List.of("IDEA", "ACTIVE", "PAUSED", "DONE")),
                    new FakeWorkItemHandler(WorkItemType.TASK,
                            List.of(withStatus(WorkItemType.TASK, "DOING", false)),
                            List.of("TODO", "DOING", "WAITING", "DONE")),
                    new FakeWorkItemHandler(WorkItemType.JOB_APPLICATION, List.of(), List.of("APPLIED")))));

            // When
            var stats = service.statsOf(UUID.randomUUID());

            // Then
            assertThat(stats).extracting(WorkItemStats::type)
                    .containsExactly(WorkItemType.TASK, WorkItemType.PROJECT, WorkItemType.JOB_APPLICATION);
            var projects = stats.get(1);
            assertThat(projects.total()).isEqualTo(3);
            assertThat(projects.open()).isEqualTo(2);
            assertThat(projects.byStatus()).containsExactly(
                    java.util.Map.entry("IDEA", 2L), java.util.Map.entry("ACTIVE", 0L),
                    java.util.Map.entry("PAUSED", 0L), java.util.Map.entry("DONE", 1L));
            assertThat(stats.get(0).byStatus()).containsEntry("DOING", 1L).containsEntry("TODO", 0L);
        }
    }
}
