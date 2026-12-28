package com.scope.workitems.internal;

import com.scope.workitems.TagCount;
import com.scope.workitems.TagIndex;
import com.scope.workitems.TagIndexService;
import com.scope.workitems.WorkItemSnapshot;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Service;

/** Construit l'index d'étiquettes à partir des libellés des tâches et des projets. */
@Service
class DefaultTagIndexService implements TagIndexService {

    private final WorkItemHandlerRegistry registry;

    DefaultTagIndexService(WorkItemHandlerRegistry registry) {
        this.registry = registry;
    }

    @Override
    public TagIndex indexFor(UUID ownerId) {
        return TagIndex.build(taggedTitles(ownerId));
    }

    @Override
    public List<TagCount> countTags(UUID ownerId) {
        var titles = taggedTitles(ownerId);
        var index = TagIndex.build(titles);
        Map<String, Integer> counts = new LinkedHashMap<>();
        for (var title : titles) {
            for (var key : index.tagsOf(title)) {
                counts.merge(key, 1, Integer::sum);
            }
        }
        return counts.entrySet().stream()
                .map(entry -> new TagCount(entry.getKey(), index.labels().getOrDefault(entry.getKey(), entry.getKey()),
                        entry.getValue()))
                .sorted(Comparator.comparingInt(TagCount::count).reversed().thenComparing(TagCount::key))
                .toList();
    }

    private List<String> taggedTitles(UUID ownerId) {
        return registry.enabledFor(ownerId).stream()
                .filter(handler -> TAGGED_TYPES.contains(handler.getSupportedType()))
                .flatMap(handler -> handler.findAll(ownerId).stream())
                .map(WorkItemSnapshot::title)
                .toList();
    }
}
