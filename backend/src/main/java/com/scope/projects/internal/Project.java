package com.scope.projects.internal;

import com.scope.workitems.WorkItemEntity;
import com.scope.workitems.WorkItemType;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/** Projet ou idée, avec ses sous-tâches ordonnées. Clos quand il est fini. */
@Entity
@Table(name = "projects")
class Project extends WorkItemEntity {

    static final int MAX_TITLE_LENGTH = 1000;

    /** Une image PNG de 128 × 128 pixels tient toujours dans cette limite, même non compressée. */
    static final int MAX_LOGO_LENGTH = 100_000;

    @Column(name = "title", nullable = false)
    private String title;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private ProjectStatus status;

    /** Petite image en « data URL », ou {@code null} pour afficher les initiales. */
    @Column(name = "logo", length = MAX_LOGO_LENGTH)
    private @Nullable String logo;

    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "project_id", nullable = false, updatable = false)
    @OrderBy("position")
    private List<Subtask> subtasks = new ArrayList<>();

    /** Réservé à JPA. */
    protected Project() {
    }

    private Project(UUID ownerId, String title, ProjectStatus status, Instant now) {
        super(ownerId, now);
        this.title = title;
        this.status = status;
    }

    /**
     * Crée un projet sans sous-tâche.
     *
     * @param ownerId propriétaire
     * @param title libellé saisi
     * @param status colonne de départ (Idée par défaut dans l'interface)
     * @param now instant de création
     * @return le nouveau projet
     */
    static Project create(UUID ownerId, String title, ProjectStatus status, Instant now) {
        return new Project(ownerId, requireText(title, MAX_TITLE_LENGTH), status, now);
    }

    @Override
    public WorkItemType getType() {
        return WorkItemType.PROJECT;
    }

    @Override
    public String getTitle() {
        return title;
    }

    @Override
    public boolean isClosed() {
        return status == ProjectStatus.DONE;
    }

    @Override
    public String getStatusCode() {
        return status.name();
    }

    ProjectStatus getStatus() {
        return status;
    }

    Optional<String> getLogo() {
        return Optional.ofNullable(logo);
    }

    /** Sous-tâches dans l'ordre d'affichage (lecture seule). */
    List<Subtask> getSubtasks() {
        return List.copyOf(subtasks);
    }

    Progress progress() {
        var done = (int) subtasks.stream().filter(Subtask::isDone).count();
        return Progress.of(done, subtasks.size());
    }

    void rename(String newTitle, Instant now) {
        this.title = requireText(newTitle, MAX_TITLE_LENGTH);
        touch(now);
    }

    void changeStatus(ProjectStatus newStatus, Instant now) {
        if (newStatus != status) {
            moveToTop();
        }
        this.status = newStatus;
        touch(now);
    }

    /**
     * Remplace ou retire le logo.
     *
     * @param newLogo image en « data URL » déjà validée, {@code null} pour revenir aux initiales
     * @param now instant de la modification
     */
    void changeLogo(@Nullable String newLogo, Instant now) {
        this.logo = newLogo;
        touch(now);
    }

    /** Ajoute une sous-tâche en fin de liste. */
    Subtask addSubtask(String subtaskTitle, Instant now) {
        var subtask = new Subtask(requireText(subtaskTitle, MAX_TITLE_LENGTH), subtasks.size());
        subtasks.add(subtask);
        touch(now);
        return subtask;
    }

    void renameSubtask(UUID subtaskId, String newTitle, Instant now) {
        subtask(subtaskId).rename(requireText(newTitle, MAX_TITLE_LENGTH));
        touch(now);
    }

    void changeSubtaskStatus(UUID subtaskId, SubtaskStatus newStatus, Instant now) {
        subtask(subtaskId).changeStatus(newStatus);
        touch(now);
    }

    /** Retire une sous-tâche et renumérote les suivantes. */
    void removeSubtask(UUID subtaskId, Instant now) {
        subtasks.remove(subtask(subtaskId));
        for (int i = 0; i < subtasks.size(); i++) {
            subtasks.get(i).moveTo(i);
        }
        touch(now);
    }

    /**
     * Remplace les sous-tâches par la liste envoyée par l'interface, dans cet
     * ordre. Une sous-tâche connue (même identifiant) est mise à jour, une
     * sous-tâche sans identifiant connu est créée, une sous-tâche absente est
     * supprimée.
     *
     * @param drafts état voulu des sous-tâches
     * @param now instant de la modification
     */
    void replaceSubtasks(List<SubtaskDraft> drafts, Instant now) {
        List<Subtask> next = new ArrayList<>();
        for (var draft : drafts) {
            var title = requireText(draft.title(), MAX_TITLE_LENGTH);
            var existing = draft.id() == null ? null : findSubtask(draft.id());
            var subtask = existing != null && !next.contains(existing) ? existing : new Subtask(title, next.size());
            subtask.rename(title);
            subtask.changeStatus(draft.status());
            subtask.moveTo(next.size());
            next.add(subtask);
        }
        subtasks.clear();
        subtasks.addAll(next);
        touch(now);
    }

    private @Nullable Subtask findSubtask(UUID subtaskId) {
        return subtasks.stream().filter(subtask -> subtask.getId().equals(subtaskId)).findFirst().orElse(null);
    }

    private Subtask subtask(UUID subtaskId) {
        return subtasks.stream()
                .filter(subtask -> subtask.getId().equals(subtaskId))
                .findFirst()
                .orElseThrow(() -> new NoSuchElementException("Sous-tâche introuvable : " + subtaskId));
    }
}
