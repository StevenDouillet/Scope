package com.scope.identity.internal.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/**
 * Jeton d'un lien envoyé par e-mail (confirmation d'adresse ou réinitialisation
 * du mot de passe, ADR 0010).
 *
 * <p>Comme pour les refresh tokens, seul le <strong>hachage SHA-256</strong> est
 * stocké. Un jeton est à <strong>usage unique</strong> et a une durée de vie courte ;
 * l'envoi d'un nouveau lien invalide les précédents de même usage.</p>
 */
@Entity
@Table(name = "email_tokens")
public class EmailToken {

    @Id
    private UUID id;

    @Column(name = "user_id", nullable = false, updatable = false)
    private UUID userId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, updatable = false)
    private EmailTokenPurpose purpose;

    /** Empreinte SHA-256 en hexadécimal, colonne `CHAR(64)` (V6). */
    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "token_hash", length = 64, nullable = false, updatable = false)
    private String tokenHash;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "expires_at", nullable = false, updatable = false)
    private Instant expiresAt;

    @Column(name = "used_at")
    private Instant usedAt;

    /** Réservé à JPA. */
    protected EmailToken() {
    }

    private EmailToken(UUID userId, EmailTokenPurpose purpose, String tokenHash, Instant now, Instant expiresAt) {
        this.id = UUID.randomUUID();
        this.userId = userId;
        this.purpose = purpose;
        this.tokenHash = tokenHash;
        this.createdAt = now;
        this.expiresAt = expiresAt;
    }

    /**
     * Enregistre un nouveau jeton.
     *
     * @param userId destinataire du lien
     * @param purpose usage du lien
     * @param tokenHash hachage SHA-256 (hexadécimal) de la valeur placée dans le lien
     * @param now instant d'émission (UTC)
     * @param expiresAt instant au-delà duquel le lien est refusé
     * @return jeton utilisable, non encore persisté
     */
    public static EmailToken issue(UUID userId, EmailTokenPurpose purpose, String tokenHash, Instant now,
            Instant expiresAt) {
        return new EmailToken(userId, purpose, tokenHash, now, expiresAt);
    }

    /**
     * @param expected usage attendu par l'opération en cours
     * @param now instant de référence
     * @return vrai si le jeton a cet usage, n'a pas servi et n'a pas expiré
     */
    public boolean isUsableFor(EmailTokenPurpose expected, Instant now) {
        return purpose == expected && usedAt == null && now.isBefore(expiresAt);
    }

    /**
     * Marque le jeton comme utilisé. Sans effet s'il l'est déjà.
     *
     * @param now instant d'utilisation
     */
    public void markUsed(Instant now) {
        if (usedAt == null) {
            usedAt = now;
        }
    }

    public UUID getId() {
        return id;
    }

    public UUID getUserId() {
        return userId;
    }

    public EmailTokenPurpose getPurpose() {
        return purpose;
    }

    public String getTokenHash() {
        return tokenHash;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getExpiresAt() {
        return expiresAt;
    }

    public Instant getUsedAt() {
        return usedAt;
    }
}
