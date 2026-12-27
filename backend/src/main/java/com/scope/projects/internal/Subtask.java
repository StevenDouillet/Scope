package com.scope.projects.internal;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;

/** Sous-tâche d'un projet. Son cycle de vie est entièrement géré par {@link Project}. */
@Entity
@Table(name = "project_subtasks")
class Subtask {

    @Id
    private UUID id;

    @Column(name = "title", nullable = false)
    private String title;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private SubtaskStatus status;

    /** Ordre d'affichage, recalculé par le projet à chaque ajout ou suppression. */
    @Column(name = "position", nullable = false)
    private int position;

    /** Réservé à JPA. */
    protected Subtask() {
    }

    Subtask(String title, int position) {
        this.id = UUID.randomUUID();
        this.title = title;
        this.status = SubtaskStatus.TODO;
        this.position = position;
    }

    UUID getId() {
        return id;
    }

    String getTitle() {
        return title;
    }

    SubtaskStatus getStatus() {
        return status;
    }

    boolean isDone() {
        return status == SubtaskStatus.DONE;
    }

    int getPosition() {
        return position;
    }

    void rename(String newTitle) {
        this.title = newTitle;
    }

    void changeStatus(SubtaskStatus newStatus) {
        this.status = newStatus;
    }

    void moveTo(int newPosition) {
        this.position = newPosition;
    }
}
