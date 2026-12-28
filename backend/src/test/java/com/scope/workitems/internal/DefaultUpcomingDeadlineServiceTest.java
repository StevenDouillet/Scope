package com.scope.workitems.internal;

import com.scope.workitems.UpcomingDeadline;
import com.scope.workitems.WorkItemType;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import static com.scope.workitems.internal.FakeWorkItemHandler.ALL_ENABLED;
import static com.scope.workitems.internal.FakeWorkItemHandler.item;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

@DisplayName("Deadlines du mois")
class DefaultUpcomingDeadlineServiceTest {

    private static final LocalDate TODAY = LocalDate.parse("2026-12-14");

    @Nested
    @DisplayName("Agrégation des trois types")
    class Upcoming {

        @Test
        @DisplayName("Liste les échéances ouvertes à moins d'un mois, retards en tête")
        void shouldListOpenDeadlinesWithinWindow() {
            // Given
            var tasks = new FakeWorkItemHandler(WorkItemType.TASK, List.of(
                    item(WorkItemType.TASK, "loin", "2027-02-01", false),
                    item(WorkItemType.TASK, "bientot", "2026-12-20", false),
                    item(WorkItemType.TASK, "retard", "2026-12-01", false),
                    item(WorkItemType.TASK, "finie", "2026-12-15", true),
                    item(WorkItemType.TASK, "sans", null, false)));
            var projects = new FakeWorkItemHandler(WorkItemType.PROJECT, List.of(
                    item(WorkItemType.PROJECT, "proj", "2026-12-31", false)));
            var jobs = new FakeWorkItemHandler(WorkItemType.JOB_APPLICATION, List.of(
                    item(WorkItemType.JOB_APPLICATION, "Acme · Dev", "2026-12-16", false),
                    item(WorkItemType.JOB_APPLICATION, "Refus", "2026-12-16", true)));
            var service = new DefaultUpcomingDeadlineService(
                    new WorkItemHandlerRegistry(ALL_ENABLED, List.of(tasks, projects, jobs)));

            // When
            var deadlines = service.upcoming(UUID.randomUUID(), TODAY, 31);

            // Then
            assertThat(deadlines)
                    .extracting(UpcomingDeadline::type, UpcomingDeadline::title, UpcomingDeadline::days)
                    .containsExactly(
                            tuple(WorkItemType.TASK, "retard", -13L),
                            tuple(WorkItemType.JOB_APPLICATION, "Acme · Dev", 2L),
                            tuple(WorkItemType.TASK, "bientot", 6L),
                            tuple(WorkItemType.PROJECT, "proj", 17L));
        }

        @Test
        @DisplayName("Départage les échéances du même jour par libellé, accents compris")
        void shouldSortSameDayByTitle() {
            // Given
            var tasks = new FakeWorkItemHandler(WorkItemType.TASK, List.of(
                    item(WorkItemType.TASK, "Zèbre", "2026-12-14", false),
                    item(WorkItemType.TASK, "école", "2026-12-14", false),
                    item(WorkItemType.TASK, "Banque", "2026-12-14", false)));
            var service = new DefaultUpcomingDeadlineService(new WorkItemHandlerRegistry(ALL_ENABLED, List.of(tasks,
                    new FakeWorkItemHandler(WorkItemType.PROJECT, List.of()),
                    new FakeWorkItemHandler(WorkItemType.JOB_APPLICATION, List.of()))));

            // When
            var deadlines = service.upcoming(UUID.randomUUID(), TODAY, 31);

            // Then
            assertThat(deadlines).extracting(UpcomingDeadline::title).containsExactly("Banque", "école", "Zèbre");
            assertThat(deadlines).extracting(UpcomingDeadline::days).containsOnly(0L);
        }
    }
}
