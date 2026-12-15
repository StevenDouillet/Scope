package com.scope.identity.internal.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import org.hibernate.annotations.Immutable;

/**
 * Réglages de connexion, stockés en base (table {@code sign_in_settings}, une seule ligne).
 *
 * <p>Ils se changent par SQL, sans redéploiement ; l'application ne fait que les lire.</p>
 */
@Entity
@Immutable
@Table(name = "sign_in_settings")
public class SignInSettings {

    /** Identifiant de l'unique ligne. */
    public static final short SINGLETON_ID = 1;

    @Id
    private short id;

    @Column(name = "password_accounts_enabled", nullable = false)
    private boolean passwordAccountsEnabled;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected SignInSettings() {
        // Pour JPA.
    }

    /**
     * @param passwordAccountsEnabled vrai si les comptes par e-mail et mot de passe sont ouverts
     * @param updatedAt instant de la dernière modification
     */
    public SignInSettings(boolean passwordAccountsEnabled, Instant updatedAt) {
        this.id = SINGLETON_ID;
        this.passwordAccountsEnabled = passwordAccountsEnabled;
        this.updatedAt = updatedAt;
    }

    /** @return vrai si l'inscription et la connexion par mot de passe sont ouvertes */
    public boolean isPasswordAccountsEnabled() {
        return passwordAccountsEnabled;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
