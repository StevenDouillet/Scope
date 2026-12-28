package com.scope.workitems.internal;

import com.scope.workitems.TagCount;
import com.scope.workitems.WorkItemType;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import static com.scope.workitems.internal.FakeWorkItemHandler.ALL_ENABLED;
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
            var service = new DefaultTagIndexService(new WorkItemHandlerRegistry(ALL_ENABLED, List.of(
                    new FakeWorkItemHandler(WorkItemType.TASK,
                            List.of(item(WorkItemType.TASK, "TT sondes", null, false))),
                    new FakeWorkItemHandler(WorkItemType.PROJECT,
                            List.of(item(WorkItemType.PROJECT, "TT carter", null, false))),
                    new FakeWorkItemHandler(WorkItemType.JOB_APPLICATION, List.of()))));

            // When
            var index = service.indexFor(UUID.randomUUID());

            // Then
            assertThat(index.labels()).containsEntry("tt", "TT");
        }

        @Test
        @DisplayName("Ignore les candidatures")
        void shouldIgnoreJobApplications() {
            // Given
            var service = new DefaultTagIndexService(new WorkItemHandlerRegistry(ALL_ENABLED, List.of(
                    new FakeWorkItemHandler(WorkItemType.TASK,
                            List.of(item(WorkItemType.TASK, "Acme relance", null, false))),
                    new FakeWorkItemHandler(WorkItemType.PROJECT, List.of()),
                    new FakeWorkItemHandler(WorkItemType.JOB_APPLICATION,
                            List.of(item(WorkItemType.JOB_APPLICATION, "Acme · Dev", null, false))))));

            // When / Then
            assertThat(service.indexFor(UUID.randomUUID()).labels()).isEmpty();
        }
    }

    @Nested
    @DisplayName("Comptage")
    class CountTags {

        @Test
        @DisplayName("Trie par nombre d'éléments puis par clé")
        void shouldSortByCountThenKey() {
            // Given
            var service = new DefaultTagIndexService(new WorkItemHandlerRegistry(ALL_ENABLED, List.of(
                    new FakeWorkItemHandler(WorkItemType.TASK, List.of(
                            item(WorkItemType.TASK, "TT sondes", null, false),
                            item(WorkItemType.TASK, "TT frein", null, false),
                            item(WorkItemType.TASK, "Montage pneu tt", null, false),
                            item(WorkItemType.TASK, "Kdo a", null, false),
                            item(WorkItemType.TASK, "Kdo b", null, false),
                            item(WorkItemType.TASK, "Acheter #courses", null, false))),
                    new FakeWorkItemHandler(WorkItemType.PROJECT, List.of(
                            item(WorkItemType.PROJECT, "Jeux a", null, false),
                            item(WorkItemType.PROJECT, "Jeux b", null, true))),
                    new FakeWorkItemHandler(WorkItemType.JOB_APPLICATION, List.of()))));

            // When
            var tags = service.countTags(UUID.randomUUID());

            // Then
            assertThat(tags).containsExactly(
                    new TagCount("tt", "TT", 3),
                    new TagCount("jeux", "Jeux", 2),
                    new TagCount("kdo", "Kdo", 2),
                    new TagCount("courses", "courses", 1));
        }
    }
}
