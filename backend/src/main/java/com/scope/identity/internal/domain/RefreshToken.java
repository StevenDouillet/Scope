package com.scope.identity.internal.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/**
 * Jeton de renouvellement (refresh token) délivré à un client connecté.
 *
 * <p>Règles (ADR 0004) :</p>
 * <ul>
 *   <li>seul le <strong>hachage SHA-256</strong> du jeton est stocké : une fuite de
 *       la base ne permet pas de se connecter ;</li>
 *   <li>un jeton est à <strong>usage unique</strong> : il est révoqué dès qu'il sert
 *       à obtenir une nouvelle paire de jetons (rotation) ;</li>
 *   <li>présenter un jeton déjà révoqué signale un vol probable : tous les jetons
 *       de l'utilisateur sont alors révoqués.</li>
 * </ul>
 */
@Entity
@Table(name = "refresh_tokens")
public class RefreshToken {

    @Id
    private UUID id;

    @Column(name = "user_id", nullable = false, updatable = false)
    private UUID userId;

    /** Empreinte SHA-256 en hexadécimal : toujours 64 caractères, colonne `CHAR(64)` (V2). */
    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "token_hash", length = 64, nullable = false, updatable = false)
    private String tokenHash;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "expires_at", nullable = false, updatable = false)
    private Instant expiresAt;

    @Column(name = "revoked_at")
    private Instant revokedAt;

    /** Réservé à JPA. */
    protected RefreshToken() {
    }

    private RefreshToken(UUID userId, String tokenHash, Instant createdAt, Instant expiresAt) {
        this.id = UUID.randomUUID();
        this.userId = userId;
        this.tokenHash = tokenHash;
        this.createdAt = createdAt;
        this.expiresAt = expiresAt;
    }

    /**
     * Enregistre un nouveau jeton.
     *
     * @param userId propriétaire du jeton
     * @param tokenHash hachage SHA-256 (hexadécimal) de la valeur remise au client
     * @param now instant d'émission (UTC)
     * @param expiresAt instant au-delà duquel le jeton est refusé
     * @return jeton actif, non encore persisté
     */
    public static RefreshToken issue(UUID userId, String tokenHash, Instant now, Instant expiresAt) {
        return new RefreshToken(userId, tokenHash, now, expiresAt);
    }

    /** @return vrai si le jeton a déjà été utilisé ou révoqué */
    public boolean isRevoked() {
        return revokedAt != null;
    }

    /**
     * @param now instant de référence
     * @return vrai si la date d'expiration est atteinte
     */
    public boolean isExpiredAt(Instant now) {
        return !now.isBefore(expiresAt);
    }

    /**
     * Révoque le jeton. Sans effet s'il l'est déjà.
     *
     * @param now instant de révocation
     */
    public void revoke(Instant now) {
        if (revokedAt == null) {
            revokedAt = now;
        }
    }

    public UUID getId() {
        return id;
    }

    public UUID getUserId() {
        return userId;
    }

    public String getTokenHash() {
        return tokenHash;
    }

    public Instant getExpiresAt() {
        return expiresAt;
    }

    public Instant getRevokedAt() {
        return revokedAt;
    }
}
