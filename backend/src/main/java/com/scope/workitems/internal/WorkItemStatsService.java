package com.scope.workitems.internal;

import com.scope.workitems.WorkItemHandler;
import com.scope.workitems.WorkItemSnapshot;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;

/** Statistiques des éléments de l'utilisateur, calculées à chaque appel (pas de cache). */
@Service
class WorkItemStatsService {

    private final WorkItemHandlerRegistry registry;

    WorkItemStatsService(WorkItemHandlerRegistry registry) {
        this.registry = registry;
    }

    /** Un décompte par type, dans l'ordre de {@link com.scope.workitems.WorkItemType}. */
    List<WorkItemStats> statsOf(UUID ownerId) {
        return registry.enabledFor(ownerId).stream()
                .sorted(Comparator.comparing(WorkItemHandler::getSupportedType))
                .map(handler -> statsOf(handler, handler.findAll(ownerId)))
                .toList();
    }

    private static WorkItemStats statsOf(WorkItemHandler handler, List<WorkItemSnapshot> items) {
        var byStatus = new LinkedHashMap<String, Long>();
        handler.getStatuses().forEach(status -> byStatus.put(status, 0L));
        items.forEach(item -> byStatus.merge(item.status(), 1L, Long::sum));
        var open = items.stream().filter(item -> !item.closed()).count();
        return new WorkItemStats(handler.getSupportedType(), items.size(), open, byStatus);
    }
}
