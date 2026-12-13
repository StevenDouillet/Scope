package com.scope.jobsearch.internal;

import com.scope.workitems.WorkItemEntity;
import com.scope.workitems.WorkItemType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import java.util.regex.Pattern;
import org.jspecify.annotations.Nullable;

/**
 * Candidature à une offre d'emploi. Close quand elle est refusée.
 *
 * <p>Règles reprises de {@code domain/jobs.ts} :</p>
 * <ul>
 *   <li>la date de candidature est posée au premier passage hors « À postuler »
 *       et n'est jamais modifiée ensuite ;</li>
 *   <li>tout changement d'étape compte comme un mouvement ;</li>
 *   <li>sans mouvement depuis {@value #FOLLOW_UP_DAYS} jours, une candidature
 *       postulée ou en entretien mérite une relance.</li>
 * </ul>
 */
@Entity
@Table(name = "job_applications")
class JobApplication extends WorkItemEntity {

    static final int FOLLOW_UP_DAYS = 7;
    static final int MAX_NAME_LENGTH = 200;
    static final int MAX_URL_LENGTH = 2048;
    static final int MAX_NOTES_LENGTH = 10_000;

    private static final Pattern HAS_SCHEME = Pattern.compile("^[a-zA-Z][a-zA-Z\\d+.-]*://.*");

    @Column(name = "company", nullable = false)
    private String company;

    @Column(name = "role", nullable = false)
    private String role;

    @Column(name = "url", nullable = false)
    private String url;

    @Column(name = "notes", nullable = false)
    private String notes;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private JobApplicationStatus status;

    @Column(name = "applied_at")
    private @Nullable Instant appliedAt;

    /** Dernier mouvement : candidature, relance, changement d'étape. */
    @Column(name = "last_activity_at", nullable = false)
    private Instant lastActivityAt;

    /** Réservé à JPA. */
    protected JobApplication() {
    }

    private JobApplication(UUID ownerId, String company, String role, String url,
            JobApplicationStatus status, Instant now) {
        super(ownerId, now);
        this.company = company;
        this.role = role;
        this.url = url;
        this.notes = "";
        this.status = status;
        this.appliedAt = status == JobApplicationStatus.WISHLIST ? null : now;
        this.lastActivityAt = now;
    }

    /**
     * Enregistre une candidature (étape « Postulé » par défaut dans l'interface).
     *
     * @param ownerId propriétaire
     * @param company entreprise, obligatoire
     * @param role poste, facultatif (chaîne vide)
     * @param url lien de l'offre, complété en {@code https://} si besoin ; vide accepté
     * @param status étape de départ
     * @param now instant de création
     * @return la candidature
     */
    static JobApplication create(UUID ownerId, String company, String role, String url,
            JobApplicationStatus status, Instant now) {
        return new JobApplication(ownerId, requireText(company, MAX_NAME_LENGTH), optionalText(role, MAX_NAME_LENGTH),
                normalizeUrl(url), status, now);
    }

    /** Ajoute {@code https://} si aucun schéma n'est présent ; une URL vide reste vide. */
    static String normalizeUrl(String input) {
        var trimmed = optionalText(input, MAX_URL_LENGTH);
        if (trimmed.isEmpty() || HAS_SCHEME.matcher(trimmed).matches()) {
            return trimmed;
        }
        return "https://" + trimmed;
    }

    private static String optionalText(String value, int maxLength) {
        var trimmed = value.strip();
        if (trimmed.length() > maxLength) {
            throw new IllegalArgumentException("Texte trop long");
        }
        return trimmed;
    }

    @Override
    public WorkItemType getType() {
        return WorkItemType.JOB_APPLICATION;
    }

    /** « Entreprise · Poste », ou l'entreprise seule sans poste. */
    @Override
    public String getTitle() {
        return role.isEmpty() ? company : company + " · " + role;
    }

    @Override
    public boolean isClosed() {
        return status == JobApplicationStatus.REJECTED;
    }

    @Override
    public String getStatusCode() {
        return status.name();
    }

    String getCompany() {
        return company;
    }

    String getRole() {
        return role;
    }

    String getUrl() {
        return url;
    }

    String getNotes() {
        return notes;
    }

    JobApplicationStatus getStatus() {
        return status;
    }

    Optional<Instant> getAppliedAt() {
        return Optional.ofNullable(appliedAt);
    }

    Instant getLastActivityAt() {
        return lastActivityAt;
    }

    /**
     * Change d'étape : date la candidature au premier envoi et compte comme un mouvement.
     *
     * @param newStatus nouvelle étape
     * @param now instant du changement
     */
    void moveTo(JobApplicationStatus newStatus, Instant now) {
        this.status = newStatus;
        if (appliedAt == null && newStatus != JobApplicationStatus.WISHLIST) {
            this.appliedAt = now;
        }
        this.lastActivityAt = now;
        touch(now);
    }

    /** Relance envoyée : compte comme un mouvement, sans changer d'étape. */
    void recordFollowUp(Instant now) {
        this.lastActivityAt = now;
        touch(now);
    }

    void edit(String newCompany, String newRole, String newUrl, String newNotes, Instant now) {
        this.company = requireText(newCompany, MAX_NAME_LENGTH);
        this.role = optionalText(newRole, MAX_NAME_LENGTH);
        this.url = normalizeUrl(newUrl);
        this.notes = optionalText(newNotes, MAX_NOTES_LENGTH);
        touch(now);
    }

    /** Postulée ou en entretien, sans mouvement depuis {@value #FOLLOW_UP_DAYS} jours. */
    boolean needsFollowUp(Instant now) {
        return status.awaitsAnswer() && Duration.between(lastActivityAt, now).toDays() >= FOLLOW_UP_DAYS;
    }
}
