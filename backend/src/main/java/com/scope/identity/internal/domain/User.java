package com.scope.identity.internal.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Utilisateur de Scope, identifié par son compte Google.
 *
 * <p>L'identifiant Google ({@code sub}) est la clé de rapprochement : l'adresse
 * e-mail et le prénom sont recopiés à chaque connexion pour suivre les
 * changements faits côté Google.</p>
 *
 * <p>L'{@link #getId() identifiant Scope} est celui placé dans le claim {@code sub}
 * des jetons d'accès et utilisé comme {@code owner_id} des données métier.</p>
 */
@Entity
@Table(name = "users")
public class User {

    /** Langue de l'interface à la création du compte. */
    public static final String DEFAULT_LANGUAGE = "fr";

    /** Langues proposées par l'interface (codes ISO 639-1). */
    public static final java.util.Set<String> SUPPORTED_LANGUAGES = java.util.Set.of("fr", "en");

    /** Longueur maximale du nom affiché. */
    public static final int MAX_DISPLAY_NAME_LENGTH = 100;

    @Id
    private UUID id;

    @Column(name = "google_subject", nullable = false, updatable = false)
    private String googleSubject;

    @Column(nullable = false)
    private String email;

    @Column(name = "first_name")
    private String firstName;

    /** Nom choisi dans les réglages pour le message d'accueil ; {@code null} par défaut. */
    @Column(name = "display_name")
    private String displayName;

    /** Langue de l'interface ({@link #SUPPORTED_LANGUAGES}). */
    @Column(name = "language", nullable = false)
    private String language = DEFAULT_LANGUAGE;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Version
    private long version;

    /** Réservé à JPA. */
    protected User() {
    }

    private User(UUID id, String googleSubject, String email, String firstName, Instant now) {
        this.id = id;
        this.googleSubject = googleSubject;
        this.email = email;
        this.firstName = firstName;
        this.createdAt = now;
        this.updatedAt = now;
    }

    /**
     * Crée un utilisateur lors de sa première connexion.
     *
     * @param googleSubject identifiant stable du compte Google
     * @param email adresse e-mail vérifiée par Google
     * @param firstName prénom fourni par Google, éventuellement {@code null}
     * @param now instant de création (UTC)
     * @return nouvel utilisateur, non encore persisté
     */
    public static User register(String googleSubject, String email, String firstName, Instant now) {
        return new User(UUID.randomUUID(), googleSubject, email, firstName, now);
    }

    /**
     * Met à jour l'e-mail et le prénom avec les valeurs actuelles du compte Google.
     *
     * @param email adresse e-mail vérifiée
     * @param firstName prénom, éventuellement {@code null}
     * @param now instant de la connexion (UTC)
     */
    public void refreshProfile(String email, String firstName, Instant now) {
        if (!Objects.equals(this.email, email) || !Objects.equals(this.firstName, firstName)) {
            this.email = email;
            this.firstName = firstName;
            this.updatedAt = now;
        }
    }

    /**
     * Enregistre les réglages choisis par l'utilisateur.
     *
     * @param displayName nom du message d'accueil ; vide ou {@code null} pour n'en afficher aucun
     * @param language code de langue parmi {@link #SUPPORTED_LANGUAGES}
     * @param now instant de la modification (UTC)
     * @throws IllegalArgumentException si la langue n'est pas proposée ou si le nom est trop long
     */
    public void changeSettings(String displayName, String language, Instant now) {
        if (!SUPPORTED_LANGUAGES.contains(language)) {
            throw new IllegalArgumentException("Langue non prise en charge : " + language);
        }
        var name = displayName == null || displayName.isBlank() ? null : displayName.strip();
        if (name != null && name.length() > MAX_DISPLAY_NAME_LENGTH) {
            throw new IllegalArgumentException("Nom trop long");
        }
        if (!Objects.equals(this.displayName, name) || !this.language.equals(language)) {
            this.displayName = name;
            this.language = language;
            this.updatedAt = now;
        }
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getLanguage() {
        return language;
    }

    public UUID getId() {
        return id;
    }

    public String getGoogleSubject() {
        return googleSubject;
    }

    public String getEmail() {
        return email;
    }

    public String getFirstName() {
        return firstName;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
