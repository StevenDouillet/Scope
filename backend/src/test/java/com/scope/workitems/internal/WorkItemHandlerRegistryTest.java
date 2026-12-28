package com.scope.workitems.internal;

import com.scope.modules.AppModule;
import com.scope.workitems.WorkItemType;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import static com.scope.workitems.internal.FakeWorkItemHandler.ALL_ENABLED;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("Registre des handlers")
class WorkItemHandlerRegistryTest {

    private static FakeWorkItemHandler handler(WorkItemType type) {
        return new FakeWorkItemHandler(type, List.of());
    }

    @Nested
    @DisplayName("Démarrage")
    class Startup {

        @Test
        @DisplayName("Résout chacun des trois types")
        void shouldResolveEachType() {
            // Given
            var task = handler(WorkItemType.TASK);
            var project = handler(WorkItemType.PROJECT);
            var job = handler(WorkItemType.JOB_APPLICATION);

            // When
            var registry = new WorkItemHandlerRegistry(ALL_ENABLED, List.of(job, task, project));

            // Then
            assertThat(registry.handlerFor(WorkItemType.TASK)).isSameAs(task);
            assertThat(registry.handlerFor(WorkItemType.PROJECT)).isSameAs(project);
            assertThat(registry.handlerFor(WorkItemType.JOB_APPLICATION)).isSameAs(job);
            assertThat(registry.all()).containsExactly(task, project, job);
        }

        @Test
        @DisplayName("Échoue s'il manque un type")
        void shouldFailWhenTypeIsMissing() {
            assertThatThrownBy(() -> new WorkItemHandlerRegistry(
                    ALL_ENABLED, List.of(handler(WorkItemType.TASK), handler(WorkItemType.PROJECT))))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("JOB_APPLICATION");
        }

        @Test
        @DisplayName("Échoue si deux handlers prennent le même type")
        void shouldFailOnDuplicateType() {
            assertThatThrownBy(() -> new WorkItemHandlerRegistry(ALL_ENABLED, List.of(
                    handler(WorkItemType.TASK), handler(WorkItemType.TASK),
                    handler(WorkItemType.PROJECT), handler(WorkItemType.JOB_APPLICATION))))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("Plusieurs handlers");
        }
    }

    @Nested
    @DisplayName("Modules désactivés")
    class DisabledModules {

        @Test
        @DisplayName("Écarte des vues transverses les types des modules désactivés")
        void shouldSkipDisabledModules() {
            // Given
            var task = handler(WorkItemType.TASK);
            var project = handler(WorkItemType.PROJECT);
            var registry = new WorkItemHandlerRegistry(owner -> Set.of(AppModule.TASKS, AppModule.WEATHER),
                    List.of(handler(WorkItemType.JOB_APPLICATION), task, project));

            // When / Then
            assertThat(registry.enabledFor(UUID.randomUUID())).containsExactly(task);
            assertThat(registry.handlerFor(WorkItemType.PROJECT)).isSameAs(project);
        }
    }
}
