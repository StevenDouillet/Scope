package com.scope.workitems.internal;

import com.scope.workitems.WorkItemType;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import static com.scope.workitems.internal.FakeWorkItemHandler.item;
import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("Index d'étiquettes d'un utilisateur")
class DefaultTagIndexServiceTest {

    @Nested
    @DisplayName("Construction")
    class IndexFor {

        @Test
        @DisplayName("Partage les étiquettes entre tâches, projets et candidatures")
        void shouldShareTagsAcrossTypes() {
            // Given : « TT » n'apparaît qu'une fois par type, mais deux fois au total.
            var service = new DefaultTagIndexService(new WorkItemHandlerRegistry(List.of(
                    new FakeWorkItemHandler(WorkItemType.TASK, List.of(item(WorkItemType.TASK, "TT sondes", null, false))),
                    new FakeWorkItemHandler(WorkItemType.PROJECT,
                            List.of(item(WorkItemType.PROJECT, "TT carter", null, false))),
                    new FakeWorkItemHandler(WorkItemType.JOB_APPLICATION, List.of()))));

            // When
            var index = service.indexFor(UUID.randomUUID());

            // Then
            assertThat(index.labels()).containsEntry("tt", "TT");
        }
    }
}
