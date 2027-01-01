package com.scope.persistence;

import com.scope.identity.internal.domain.EmailToken;
import com.scope.identity.internal.domain.EmailTokenPurpose;
import com.scope.identity.internal.domain.Theme;
import com.scope.identity.internal.domain.ThemeStyle;
import com.scope.identity.internal.domain.User;
import com.scope.identity.internal.domain.SignInSettings;
import com.scope.identity.internal.infrastructure.EmailTokenRepository;
import com.scope.identity.internal.infrastructure.SignInSettingsRepository;
import com.scope.identity.internal.infrastructure.UserRepository;
import java.time.Instant;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Comptes par e-mail et liens envoyés par e-mail sur un vrai PostgreSQL (ignoré sans Docker). */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Testcontainers(disabledWithoutDocker = true)
@DisplayName("Persistance des comptes par e-mail")
class EmailAccountPersistenceTest {

    @Container
    @ServiceConnection
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:18-alpine");

    private static final Instant NOW = Instant.parse("2026-12-14T10:00:00Z");

    @Autowired
    private UserRepository users;
    @Autowired
    private EmailTokenRepository emailTokens;
    @Autowired
    private SignInSettingsRepository signInSettings;
    @Autowired
    private TestEntityManager entityManager;
    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Nested
    @DisplayName("Utilisateurs")
    class Users {

        @Test
        @DisplayName("Relit les retouches d'un thème telles qu'enregistrées")
        void shouldStoreThemeStyles() {
            // Given
            var style = new ThemeStyle(Map.of(ThemeStyle.Color.PRIMARY, "#a8573f"), ThemeStyle.Font.LORA, null,
                    ThemeStyle.Corners.ROUND);
            var user = users.saveAndFlush(User.registerWithPassword("a@example.com", "{bcrypt}hash", "fr", NOW));
            user.customizeTheme(Theme.GARDEN, style, NOW);
            entityManager.flush();
            entityManager.clear();

            // When
            var found = users.findById(user.getId());

            // Then
            assertThat(found).hasValueSatisfying(stored ->
                    assertThat(stored.getThemeStyles()).containsOnly(Map.entry(Theme.GARDEN, style)));
        }

        @Test
        @DisplayName("Enregistre un compte sans Google et le retrouve par son adresse")
        void shouldStoreEmailOnlyAccount() {
            // Given
            var user = users.save(User.registerWithPassword("Steven@Example.com", "{bcrypt}hash", "en", NOW));
            entityManager.flush();
            entityManager.clear();

            // When
            var found = users.findByEmail("steven@example.com");

            // Then
            assertThat(found).hasValueSatisfying(stored -> {
                assertThat(stored.getId()).isEqualTo(user.getId());
                assertThat(stored.getGoogleSubject()).isNull();
                assertThat(stored.getPasswordHash()).isEqualTo("{bcrypt}hash");
                assertThat(stored.isEmailVerified()).isFalse();
            });
        }

        @Test
        @DisplayName("Refuse un compte sans Google ni mot de passe")
        void shouldRequireSomeCredential() {
            // When / Then
            assertThatThrownBy(() -> jdbcTemplate.update("""
                    INSERT INTO users (id, email, created_at, updated_at)
                    VALUES (gen_random_uuid(), 'a@example.com', now(), now())"""))
                    .isInstanceOf(DataIntegrityViolationException.class);
        }

        @Test
        @DisplayName("Refuse une adresse qui n'est pas en minuscules")
        void shouldRequireLowercaseEmail() {
            // When / Then
            assertThatThrownBy(() -> jdbcTemplate.update("""
                    INSERT INTO users (id, email, password_hash, created_at, updated_at)
                    VALUES (gen_random_uuid(), 'A@example.com', '{bcrypt}hash', now(), now())"""))
                    .isInstanceOf(DataIntegrityViolationException.class);
        }
    }

    @Nested
    @DisplayName("Liens envoyés par e-mail")
    class Tokens {

        @Test
        @DisplayName("Retrouve un lien par son hachage et sait s'il en a été émis un récemment")
        void shouldFindTokenAndDetectRecentOne() {
            // Given
            var user = users.save(User.registerWithPassword("a@example.com", "{bcrypt}hash", "fr", NOW));
            emailTokens.save(EmailToken.issue(user.getId(), EmailTokenPurpose.VERIFY_EMAIL, "a".repeat(64), NOW,
                    NOW.plusSeconds(3600)));
            entityManager.flush();
            entityManager.clear();

            // When / Then
            assertThat(emailTokens.findByTokenHash("a".repeat(64)))
                    .hasValueSatisfying(token -> assertThat(token.getPurpose()).isEqualTo(EmailTokenPurpose.VERIFY_EMAIL));
            assertThat(emailTokens.existsByUserIdAndPurposeAndCreatedAtAfter(user.getId(),
                    EmailTokenPurpose.VERIFY_EMAIL, NOW.minusSeconds(60))).isTrue();
            assertThat(emailTokens.existsByUserIdAndPurposeAndCreatedAtAfter(user.getId(),
                    EmailTokenPurpose.RESET_PASSWORD, NOW.minusSeconds(60))).isFalse();
        }

        @Test
        @DisplayName("Invalide seulement les liens actifs de l'usage visé")
        void shouldInvalidateOnlyActiveTokensOfPurpose() {
            // Given
            var user = users.save(User.registerWithPassword("a@example.com", "{bcrypt}hash", "fr", NOW));
            var verify = emailTokens.save(EmailToken.issue(user.getId(), EmailTokenPurpose.VERIFY_EMAIL,
                    "b".repeat(64), NOW, NOW.plusSeconds(3600)));
            var reset = emailTokens.save(EmailToken.issue(user.getId(), EmailTokenPurpose.RESET_PASSWORD,
                    "c".repeat(64), NOW, NOW.plusSeconds(3600)));
            entityManager.flush();

            // When
            int invalidated = emailTokens.invalidateActive(user.getId(), EmailTokenPurpose.VERIFY_EMAIL,
                    NOW.plusSeconds(1));
            entityManager.clear();

            // Then
            assertThat(invalidated).isEqualTo(1);
            assertThat(emailTokens.findById(verify.getId())).hasValueSatisfying(
                    token -> assertThat(token.getUsedAt()).isEqualTo(NOW.plusSeconds(1)));
            assertThat(emailTokens.findById(reset.getId())).hasValueSatisfying(
                    token -> assertThat(token.getUsedAt()).isNull());
        }
    }

    @Nested
    @DisplayName("Réglages de connexion")
    class SignInSettingsRow {

        @Test
        @DisplayName("Ferment les comptes par e-mail après la migration")
        void shouldClosePasswordAccountsByDefault() {
            // When
            var settings = signInSettings.findById(SignInSettings.SINGLETON_ID);

            // Then
            assertThat(settings).hasValueSatisfying(s -> assertThat(s.isPasswordAccountsEnabled()).isFalse());
        }

        @Test
        @DisplayName("N'acceptent qu'une seule ligne")
        void shouldKeepSingleRow() {
            assertThatThrownBy(() -> jdbcTemplate.update(
                    "INSERT INTO sign_in_settings (id, password_accounts_enabled, updated_at) VALUES (2, TRUE, now())"))
                    .isInstanceOf(DataIntegrityViolationException.class);
        }
    }
}
