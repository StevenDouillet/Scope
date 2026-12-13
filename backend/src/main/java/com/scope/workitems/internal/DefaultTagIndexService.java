package com.scope.workitems.internal;

import com.scope.workitems.TagIndex;
import com.scope.workitems.TagIndexService;
import com.scope.workitems.WorkItemSnapshot;
import java.util.UUID;
import org.springframework.stereotype.Service;

/** Construit l'index d'étiquettes à partir des libellés renvoyés par les trois handlers. */
@Service
class DefaultTagIndexService implements TagIndexService {

    private final WorkItemHandlerRegistry registry;

    DefaultTagIndexService(WorkItemHandlerRegistry registry) {
        this.registry = registry;
    }

    @Override
    public TagIndex indexFor(UUID ownerId) {
        var titles = registry.all().stream()
                .flatMap(handler -> handler.findAll(ownerId).stream())
                .map(WorkItemSnapshot::title)
                .toList();
        return TagIndex.build(titles);
    }
}
