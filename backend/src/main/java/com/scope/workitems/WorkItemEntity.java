package com.scope.workitems;

import jakarta.persistence.Column;
import jakarta.persistence.Id;
import jakarta.persistence.MappedSuperclass;
import jakarta.persistence.Version;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/**
 * Colonnes techniques partagées par les tables {@code tasks}, {@code projects}
 * et {@code job_applications} (pas d'héritage de tables, chaque type a la sienne).
 *
 * <p>Les dates sont fournies par l'appelant (horloge injectable) : l'entité ne lit
 * jamais l'heure système. {@code version} sert au verrouillage optimiste.</p>
 */
@MappedSuperclass
public abstract class WorkItemEntity implements WorkItem {

    @Id
    private UUID id;

    @Column(name = "owner_id", nullable = false, updatable = false)
    private UUID ownerId;

    @Column(name = "deadline")
    private @Nullable LocalDate deadline;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    /** Rang dans la colonne du kanban, à partir de 1 ; 0 tant que la carte n'a pas été placée. */
    @Column(name = "position", nullable = false)
    private int position;

    @Version
    @Column(name = "version", nullable = false)
    private long version;

    /** Réservé à JPA. */
    protected WorkItemEntity() {
    }

    /**
     * @param ownerId propriétaire, toujours issu du jeton de l'utilisateur
     * @param now instant de création
     */
    protected WorkItemEntity(UUID ownerId, Instant now) {
        this.id = UUID.randomUUID();
        this.ownerId = ownerId;
        this.createdAt = now;
        this.updatedAt = now;
    }

    @Override
    public UUID getId() {
        return id;
    }

    @Override
    public UUID getOwnerId() {
        return ownerId;
    }

    @Override
    public Optional<LocalDate> getDeadline() {
        return Optional.ofNullable(deadline);
    }

    @Override
    public Instant getCreatedAt() {
        return createdAt;
    }

    @Override
    public Instant getUpdatedAt() {
        return updatedAt;
    }

    /**
     * Pose ou retire l'échéance.
     *
     * @param newDeadline nouvelle échéance, {@code null} pour la retirer
     * @param now instant de la modification
     */
    public void changeDeadline(@Nullable LocalDate newDeadline, Instant now) {
        this.deadline = newDeadline;
        touch(now);
    }

    /** Rang dans la colonne du kanban ; 0 = pas placée, affichée en tête de colonne. */
    public int getPosition() {
        return position;
    }

    /**
     * Place la carte dans sa colonne. L'ordre n'est pas une modification du contenu :
     * la date de dernière modification ne change pas.
     *
     * @param newPosition rang à partir de 1
     */
    void placeAt(int newPosition) {
        this.position = newPosition;
    }

    /** Remet la carte en tête de sa colonne (nouvelle colonne, nouvelle priorité). */
    protected final void moveToTop() {
        this.position = 0;
    }

    /** Enregistre l'instant de la dernière modification. */
    protected final void touch(Instant now) {
        this.updatedAt = now;
    }

    /**
     * Vérifie qu'un libellé saisi n'est pas vide et le nettoie.
     *
     * @param value texte saisi
     * @param maxLength longueur maximale acceptée
     * @return le texte sans espaces de début et de fin
     * @throws IllegalArgumentException si le texte est vide ou trop long
     */
    protected static String requireText(String value, int maxLength) {
        var trimmed = value.strip();
        if (trimmed.isEmpty() || trimmed.length() > maxLength) {
            throw new IllegalArgumentException("Texte vide ou trop long");
        }
        return trimmed;
    }
}
