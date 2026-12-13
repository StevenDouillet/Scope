package com.scope.workitems.internal;

import com.scope.workitems.UpcomingDeadline;
import com.scope.workitems.UpcomingDeadlineService;
import com.scope.workitems.WorkItemSnapshot;
import java.text.Collator;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;
import org.springframework.stereotype.Service;

/**
 * Agrège les échéances des trois handlers (port de {@code upcomingDeadlines}).
 * Les éléments clos (terminés, refusés) sont exclus par les handlers.
 */
@Service
class DefaultUpcomingDeadlineService implements UpcomingDeadlineService {

    private final WorkItemHandlerRegistry registry;

    DefaultUpcomingDeadlineService(WorkItemHandlerRegistry registry) {
        this.registry = registry;
    }

    @Override
    public List<UpcomingDeadline> upcoming(UUID ownerId, LocalDate today, int windowDays) {
        var until = today.plusDays(windowDays);
        var collator = Collator.getInstance(Locale.FRENCH);
        return registry.all().stream()
                .flatMap(handler -> handler.findOpenWithDeadlineUntil(ownerId, until).stream())
                .map(item -> toDeadline(item, today))
                .sorted(Comparator.comparingLong(UpcomingDeadline::days)
                        .thenComparing(UpcomingDeadline::title, collator))
                .toList();
    }

    private static UpcomingDeadline toDeadline(WorkItemSnapshot item, LocalDate today) {
        var deadline = Objects.requireNonNull(item.deadline(), "échéance attendue");
        return new UpcomingDeadline(item.type(), item.id(), item.title(), deadline,
                ChronoUnit.DAYS.between(today, deadline));
    }
}
