package com.scope.identity.internal.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Duration;
import java.time.Instant;
import java.util.Collections;
import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/**
 * Utilisateur de Scope.
 *
 * <p>Deux façons de se connecter, cumulables sur un même compte (ADR 0010) :</p>
 * <ul>
 *   <li><strong>Google</strong> : l'identifiant Google ({@code sub}) rattache le compte ;
 *       l'adresse et le prénom sont recopiés à chaque connexion ;</li>
 *   <li><strong>e-mail et mot de passe</strong> : utilisable une fois l'adresse
 *       confirmée par le lien reçu par e-mail.</li>
 * </ul>
 *
 * <p>L'adresse e-mail est unique et stockée en minuscules ({@link #normalizeEmail}).
 * L'{@link #getId() identifiant Scope} est celui placé dans le claim {@code sub}
 * des jetons d'accès et utilisé comme {@code owner_id} des données métier.</p>
 */
@Entity
@Table(name = "users")
public class User {

    /** Langue de l'interface à la création du compte. */
    public static final String DEFAULT_LANGUAGE = "fr";

    /** Langues proposées par l'interface (codes ISO 639-1). */
    public static final Set<String> SUPPORTED_LANGUAGES = Set.of("fr", "en");

    /** Longueur maximale du nom affiché. */
    public static final int MAX_DISPLAY_NAME_LENGTH = 100;

    @Id
    private UUID id;

    /** Identifiant du compte Google rattaché ; {@code null} pour un compte e-mail seul. */
    @Column(name = "google_subject")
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

    /** Thème de l'interface. */
    @Enumerated(EnumType.STRING)
    @Column(name = "theme", nullable = false)
    private Theme theme = Theme.MIDNIGHT;

    /** Retouches de l'utilisateur, par thème ; un thème absent garde son aspect d'origine. */
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "theme_styles", nullable = false)
    private Map<Theme, ThemeStyle> themeStyles = Map.of();

    /** Hachage du mot de passe ; {@code null} si le compte n'en a pas. */
    @Column(name = "password_hash")
    private String passwordHash;

    /** Instant de confirmation de l'adresse ; {@code null} tant qu'elle n'est pas confirmée. */
    @Column(name = "email_verified_at")
    private Instant emailVerifiedAt;

    @Column(name = "failed_login_attempts", nullable = false)
    private int failedLoginAttempts;

    @Column(name = "locked_until")
    private Instant lockedUntil;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Version
    private long version;

    /** Réservé à JPA. */
    protected User() {
    }

    private User(String googleSubject, String email, String firstName, Instant now) {
        this.id = UUID.randomUUID();
        this.googleSubject = googleSubject;
        this.email = normalizeEmail(email);
        this.firstName = firstName;
        this.createdAt = now;
        this.updatedAt = now;
    }

    /**
     * Met une adresse sous la forme stockée : sans espaces autour, en minuscules.
     *
     * @param email adresse saisie ou fournie par Google
     * @return adresse normalisée
     */
    public static String normalizeEmail(String email) {
        return email.strip().toLowerCase(Locale.ROOT);
    }

    /**
     * Crée un utilisateur lors de sa première connexion Google. L'adresse, vérifiée
     * par Google, est considérée comme confirmée.
     *
     * @param googleSubject identifiant stable du compte Google
     * @param email adresse e-mail vérifiée par Google
     * @param firstName prénom fourni par Google, éventuellement {@code null}
     * @param now instant de création (UTC)
     * @return nouvel utilisateur, non encore persisté
     */
    public static User register(String googleSubject, String email, String firstName, Instant now) {
        var user = new User(Objects.requireNonNull(googleSubject), email, firstName, now);
        user.emailVerifiedAt = now;
        return user;
    }

    /**
     * Crée un compte avec un e-mail et un mot de passe. L'adresse reste à confirmer.
     *
     * @param email adresse saisie
     * @param passwordHash mot de passe déjà haché
     * @param language langue de l'interface au moment de l'inscription
     * @param now instant de création (UTC)
     * @return nouvel utilisateur, non encore persisté
     * @throws IllegalArgumentException si la langue n'est pas proposée
     */
    public static User registerWithPassword(String email, String passwordHash, String language, Instant now) {
        requireSupportedLanguage(language);
        var user = new User(null, email, null, now);
        user.passwordHash = Objects.requireNonNull(passwordHash);
        user.language = language;
        return user;
    }

    /**
     * Met à jour l'e-mail et le prénom avec les valeurs actuelles du compte Google.
     *
     * @param email adresse e-mail vérifiée
     * @param firstName prénom, éventuellement {@code null}
     * @param now instant de la connexion (UTC)
     */
    public void refreshProfile(String email, String firstName, Instant now) {
        var normalized = normalizeEmail(email);
        if (!Objects.equals(this.email, normalized) || !Objects.equals(this.firstName, firstName)) {
            this.email = normalized;
            this.firstName = firstName;
            this.updatedAt = now;
        }
    }

    /**
     * Rattache un compte Google à ce compte, trouvé par son adresse.
     *
     * <p>Google garantit que la personne possède l'adresse : elle est donc confirmée.
     * Si elle ne l'était pas encore, le mot de passe est effacé, car il a pu être
     * choisi par quelqu'un d'autre lors d'une inscription jamais confirmée.</p>
     *
     * @param subject identifiant stable du compte Google
     * @param firstName prénom fourni par Google
     * @param now instant de la connexion (UTC)
     */
    public void linkGoogleAccount(String subject, String firstName, Instant now) {
        if (!isEmailVerified()) {
            passwordHash = null;
            emailVerifiedAt = now;
        }
        googleSubject = Objects.requireNonNull(subject);
        this.firstName = firstName;
        updatedAt = now;
    }

    /**
     * Confirme l'adresse e-mail. Sans effet si elle l'est déjà.
     *
     * @param now instant de la confirmation (UTC)
     */
    public void confirmEmail(Instant now) {
        if (emailVerifiedAt == null) {
            emailVerifiedAt = now;
            updatedAt = now;
        }
    }

    /**
     * Remplace le mot de passe après une réinitialisation par e-mail : l'adresse est
     * ainsi prouvée, donc confirmée, et un éventuel blocage est levé.
     *
     * @param newPasswordHash nouveau mot de passe déjà haché
     * @param now instant de la modification (UTC)
     */
    public void resetPassword(String newPasswordHash, Instant now) {
        passwordHash = Objects.requireNonNull(newPasswordHash);
        confirmEmail(now);
        failedLoginAttempts = 0;
        lockedUntil = null;
        updatedAt = now;
    }

    /**
     * Compte un échec de connexion ; au-delà du seuil, bloque la connexion par mot
     * de passe pendant la durée donnée et repart de zéro.
     *
     * @param maxAttempts nombre d'échecs consécutifs tolérés
     * @param lockDuration durée du blocage
     * @param now instant de l'échec (UTC)
     */
    public void recordFailedLogin(int maxAttempts, Duration lockDuration, Instant now) {
        failedLoginAttempts += 1;
        if (failedLoginAttempts >= maxAttempts) {
            lockedUntil = now.plus(lockDuration);
            failedLoginAttempts = 0;
        }
    }

    /** Remet le compteur d'échecs à zéro après une connexion réussie. */
    public void recordSuccessfulLogin() {
        failedLoginAttempts = 0;
        lockedUntil = null;
    }

    /**
     * @param now instant de référence
     * @return vrai si la connexion par mot de passe est bloquée à cet instant
     */
    public boolean isLockedAt(Instant now) {
        return lockedUntil != null && now.isBefore(lockedUntil);
    }

    /** @return vrai si l'adresse e-mail est confirmée */
    public boolean isEmailVerified() {
        return emailVerifiedAt != null;
    }

    /** @return vrai si le compte peut se connecter avec un mot de passe */
    public boolean hasPassword() {
        return passwordHash != null;
    }

    /**
     * Enregistre les réglages choisis par l'utilisateur.
     *
     * @param displayName nom du message d'accueil ; vide ou {@code null} pour n'en afficher aucun
     * @param language code de langue parmi {@link #SUPPORTED_LANGUAGES}
     * @param theme thème de l'interface ; {@code null} pour garder l'actuel
     * @param now instant de la modification (UTC)
     * @throws IllegalArgumentException si la langue n'est pas proposée ou si le nom est trop long
     */
    public void changeSettings(String displayName, String language, Theme theme, Instant now) {
        requireSupportedLanguage(language);
        var name = displayName == null || displayName.isBlank() ? null : displayName.strip();
        if (name != null && name.length() > MAX_DISPLAY_NAME_LENGTH) {
            throw new IllegalArgumentException("Nom trop long");
        }
        var newTheme = theme == null ? this.theme : theme;
        if (!Objects.equals(this.displayName, name) || !this.language.equals(language) || this.theme != newTheme) {
            this.displayName = name;
            this.language = language;
            this.theme = newTheme;
            this.updatedAt = now;
        }
    }

    /**
     * Enregistre les retouches de l'utilisateur sur un thème, à la place des précédentes.
     *
     * @param theme thème retouché
     * @param style retouches ; sans aucune, le thème retrouve son aspect d'origine
     * @param now instant de la modification (UTC)
     */
    public void customizeTheme(Theme theme, ThemeStyle style, Instant now) {
        var styles = new EnumMap<Theme, ThemeStyle>(Theme.class);
        styles.putAll(themeStyles);
        if (style.unchanged()) {
            styles.remove(theme);
        } else {
            styles.put(theme, style);
        }
        if (!styles.equals(themeStyles)) {
            this.themeStyles = styles;
            this.updatedAt = now;
        }
    }

    private static void requireSupportedLanguage(String language) {
        if (!SUPPORTED_LANGUAGES.contains(language)) {
            throw new IllegalArgumentException("Langue non prise en charge : " + language);
        }
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getLanguage() {
        return language;
    }

    /** @return retouches par thème, en lecture seule */
    public Map<Theme, ThemeStyle> getThemeStyles() {
        return Collections.unmodifiableMap(themeStyles);
    }

    public Theme getTheme() {
        return theme;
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

    public String getPasswordHash() {
        return passwordHash;
    }

    public Instant getEmailVerifiedAt() {
        return emailVerifiedAt;
    }

    public int getFailedLoginAttempts() {
        return failedLoginAttempts;
    }

    public Instant getLockedUntil() {
        return lockedUntil;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
