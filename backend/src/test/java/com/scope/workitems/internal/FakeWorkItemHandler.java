package com.scope.workitems.internal;

import com.scope.modules.AppModule;
import com.scope.modules.ModuleActivation;
import com.scope.workitems.WorkItemHandler;
import com.scope.workitems.WorkItemSnapshot;
import com.scope.workitems.WorkItemType;
import java.time.LocalDate;
import java.util.EnumSet;
import java.util.List;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/** Handler en mémoire pour tester les services transverses sans base. */
record FakeWorkItemHandler(WorkItemType type, List<WorkItemSnapshot> items, List<String> statuses)
        implements WorkItemHandler {

    /** Utilisateur qui n'a désactivé aucun module. */
    static final ModuleActivation ALL_ENABLED = ownerId -> EnumSet.allOf(AppModule.class);

    FakeWorkItemHandler(WorkItemType type, List<WorkItemSnapshot> items) {
        this(type, items, List.of("ANY"));
    }

    @Override
    public List<String> getStatuses() {
        return statuses;
    }

    @Override
    public WorkItemType getSupportedType() {
        return type;
    }

    @Override
    public List<WorkItemSnapshot> findAll(UUID ownerId) {
        return items;
    }

    @Override
    public List<WorkItemSnapshot> findOpenWithDeadlineUntil(UUID ownerId, LocalDate until) {
        return items.stream()
                .filter(item -> !item.closed() && item.deadline() != null && !item.deadline().isAfter(until))
                .toList();
    }

    @Override
    public void changeDeadline(UUID ownerId, UUID id, @Nullable LocalDate deadline) {
        throw new UnsupportedOperationException();
    }

    @Override
    public void reorder(UUID ownerId, List<UUID> ids) {
        throw new UnsupportedOperationException();
    }

    @Override
    public void delete(UUID ownerId, UUID id) {
        throw new UnsupportedOperationException();
    }

    static WorkItemSnapshot withStatus(WorkItemType type, String status, boolean closed) {
        return new WorkItemSnapshot(UUID.randomUUID(), type, status, null, closed, status);
    }

    static WorkItemSnapshot item(WorkItemType type, String title, @Nullable String deadline, boolean closed) {
        return new WorkItemSnapshot(UUID.randomUUID(), type, title,
                deadline == null ? null : LocalDate.parse(deadline), closed, "ANY");
    }
}
