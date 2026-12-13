package com.scope.projects.internal;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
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

    @Column(name = "done", nullable = false)
    private boolean done;

    /** Ordre d'affichage, recalculé par le projet à chaque ajout ou suppression. */
    @Column(name = "position", nullable = false)
    private int position;

    /** Réservé à JPA. */
    protected Subtask() {
    }

    Subtask(String title, int position) {
        this.id = UUID.randomUUID();
        this.title = title;
        this.position = position;
    }

    UUID getId() {
        return id;
    }

    String getTitle() {
        return title;
    }

    boolean isDone() {
        return done;
    }

    int getPosition() {
        return position;
    }

    void rename(String newTitle) {
        this.title = newTitle;
    }

    void markDone(boolean value) {
        this.done = value;
    }

    void moveTo(int newPosition) {
        this.position = newPosition;
    }
}
