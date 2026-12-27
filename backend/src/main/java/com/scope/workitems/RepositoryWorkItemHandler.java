package com.scope.workitems;

import java.time.Clock;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.springframework.transaction.annotation.Transactional;

/**
 * Implémentation de {@link WorkItemHandler} adossée à un {@link WorkItemRepository}.
 *
 * <p>Les modules n'ont qu'à indiquer leur type et leur dépôt ; les règles propres
 * au type (ce qui est « clos », le libellé) restent dans l'entité.</p>
 *
 * @param <E> entité concrète
 */
public abstract class RepositoryWorkItemHandler<E extends WorkItemEntity> implements WorkItemHandler {

    private final WorkItemType type;
    private final List<String> statuses;
    private final WorkItemRepository<E> repository;
    private final Clock clock;

    /**
     * @param type type pris en charge
     * @param statuses statuts du type, dans l'ordre d'affichage
     * @param repository dépôt du module
     * @param clock horloge de l'application
     */
    protected RepositoryWorkItemHandler(WorkItemType type, Enum<?>[] statuses, WorkItemRepository<E> repository,
            Clock clock) {
        this.type = type;
        this.statuses = java.util.Arrays.stream(statuses).map(Enum::name).toList();
        this.repository = repository;
        this.clock = clock;
    }

    @Override
    public WorkItemType getSupportedType() {
        return type;
    }

    @Override
    public List<String> getStatuses() {
        return statuses;
    }

    @Override
    @Transactional(readOnly = true)
    public List<WorkItemSnapshot> findAll(UUID ownerId) {
        return repository.findByOwnerId(ownerId).stream().map(WorkItemSnapshot::of).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<WorkItemSnapshot> findOpenWithDeadlineUntil(UUID ownerId, LocalDate until) {
        return repository.findByOwnerIdAndDeadlineLessThanEqual(ownerId, until).stream()
                .filter(item -> !item.isClosed())
                .map(WorkItemSnapshot::of)
                .toList();
    }

    @Override
    @Transactional
    public void changeDeadline(UUID ownerId, UUID id, @Nullable LocalDate deadline) {
        load(ownerId, id).changeDeadline(deadline, clock.instant());
    }

    @Override
    @Transactional
    public void reorder(UUID ownerId, List<UUID> ids) {
        var ranks = new HashMap<UUID, Integer>();
        ids.forEach(id -> ranks.putIfAbsent(id, ranks.size() + 1));
        for (var item : repository.findByOwnerId(ownerId)) {
            var rank = ranks.get(item.getId());
            if (rank != null) {
                item.placeAt(rank);
            }
        }
    }

    @Override
    @Transactional
    public void delete(UUID ownerId, UUID id) {
        repository.delete(load(ownerId, id));
    }

    private E load(UUID ownerId, UUID id) {
        return repository.findByIdAndOwnerId(id, ownerId)
                .orElseThrow(() -> new WorkItemNotFoundException(type, id));
    }
}
