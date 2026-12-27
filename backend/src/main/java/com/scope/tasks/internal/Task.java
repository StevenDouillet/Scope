package com.scope.tasks.internal;

import com.scope.workitems.WorkItemEntity;
import com.scope.workitems.WorkItemType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/** Tâche du quotidien. Close quand elle est terminée. */
@Entity
@Table(name = "tasks")
class Task extends WorkItemEntity {

    static final int MAX_TITLE_LENGTH = 1000;

    @Column(name = "title", nullable = false)
    private String title;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private TaskStatus status;

    @Column(name = "priority", nullable = false)
    private boolean priority;

    /** Réservé à JPA. */
    protected Task() {
    }

    private Task(UUID ownerId, String title, TaskStatus status, boolean priority, Instant now) {
        super(ownerId, now);
        this.title = title;
        this.status = status;
        this.priority = priority;
    }

    /**
     * Crée une tâche.
     *
     * @param ownerId propriétaire
     * @param title libellé saisi (espaces retirés, non vide)
     * @param status colonne de départ
     * @param priority tâche prioritaire
     * @param now instant de création
     * @return la nouvelle tâche
     */
    static Task create(UUID ownerId, String title, TaskStatus status, boolean priority, Instant now) {
        return new Task(ownerId, requireText(title, MAX_TITLE_LENGTH), status, priority, now);
    }

    @Override
    public WorkItemType getType() {
        return WorkItemType.TASK;
    }

    @Override
    public String getTitle() {
        return title;
    }

    @Override
    public boolean isClosed() {
        return status == TaskStatus.DONE;
    }

    @Override
    public String getStatusCode() {
        return status.name();
    }

    TaskStatus getStatus() {
        return status;
    }

    boolean isPriority() {
        return priority;
    }

    void rename(String newTitle, Instant now) {
        this.title = requireText(newTitle, MAX_TITLE_LENGTH);
        touch(now);
    }

    void changeStatus(TaskStatus newStatus, Instant now) {
        if (newStatus != status) {
            moveToTop();
        }
        this.status = newStatus;
        touch(now);
    }

    void changePriority(boolean newPriority, Instant now) {
        if (newPriority && !priority) {
            moveToTop();
        }
        this.priority = newPriority;
        touch(now);
    }
}
