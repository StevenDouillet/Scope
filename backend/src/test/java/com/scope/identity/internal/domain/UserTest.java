package com.scope.identity.internal.domain;

import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("Utilisateur")
class UserTest {

    private static final Instant NOW = Instant.parse("2026-12-14T10:00:00Z");

    @Nested
    @DisplayName("Création")
    class Creation {

        @Test
        @DisplayName("Stocke l'adresse en minuscules, sans espaces autour")
        void shouldNormalizeEmail() {
            // When
            var user = User.registerWithPassword("  Steven@Example.COM ", "{bcrypt}hash", "fr", NOW);

            // Then
            assertThat(user.getEmail()).isEqualTo("steven@example.com");
        }

        @Test
        @DisplayName("Un compte e-mail est à confirmer ; un compte Google est confirmé")
        void shouldTrackVerification() {
            // When
            var byEmail = User.registerWithPassword("a@example.com", "{bcrypt}hash", "en", NOW);
            var byGoogle = User.register("sub", "b@example.com", "B", NOW);

            // Then
            assertThat(byEmail.isEmailVerified()).isFalse();
            assertThat(byEmail.getLanguage()).isEqualTo("en");
            assertThat(byGoogle.isEmailVerified()).isTrue();
            assertThat(byGoogle.hasPassword()).isFalse();
        }

        @Test
        @DisplayName("Refuse une langue non proposée")
        void shouldRejectUnsupportedLanguage() {
            // When / Then
            assertThatThrownBy(() -> User.registerWithPassword("a@example.com", "{bcrypt}hash", "de", NOW))
                    .isInstanceOf(IllegalArgumentException.class);
        }
    }

    @Nested
    @DisplayName("Rattachement d'un compte Google")
    class LinkGoogle {

        @Test
        @DisplayName("Garde le mot de passe d'un compte confirmé")
        void shouldKeepPasswordOfVerifiedAccount() {
            // Given
            var user = User.registerWithPassword("a@example.com", "{bcrypt}hash", "fr", NOW);
            user.confirmEmail(NOW);

            // When
            user.linkGoogleAccount("sub", "Alex", NOW);

            // Then
            assertThat(user.getGoogleSubject()).isEqualTo("sub");
            assertThat(user.getFirstName()).isEqualTo("Alex");
            assertThat(user.hasPassword()).isTrue();
        }

        @Test
        @DisplayName("Efface le mot de passe d'un compte jamais confirmé et confirme l'adresse")
        void shouldDropPasswordOfUnverifiedAccount() {
            // Given
            var user = User.registerWithPassword("a@example.com", "{bcrypt}hash", "fr", NOW);

            // When
            user.linkGoogleAccount("sub", null, NOW);

            // Then
            assertThat(user.hasPassword()).isFalse();
            assertThat(user.isEmailVerified()).isTrue();
        }
    }

    @Nested
    @DisplayName("Échecs de connexion")
    class FailedLogins {

        @Test
        @DisplayName("Bloque au seuil, pour la durée donnée, puis repart de zéro")
        void shouldLockAtThreshold() {
            // Given
            var user = User.registerWithPassword("a@example.com", "{bcrypt}hash", "fr", NOW);

            // When
            user.recordFailedLogin(2, Duration.ofMinutes(15), NOW);
            var lockedAfterOne = user.isLockedAt(NOW);
            user.recordFailedLogin(2, Duration.ofMinutes(15), NOW);

            // Then
            assertThat(lockedAfterOne).isFalse();
            assertThat(user.isLockedAt(NOW.plus(Duration.ofMinutes(14)))).isTrue();
            assertThat(user.isLockedAt(NOW.plus(Duration.ofMinutes(15)))).isFalse();
            assertThat(user.getFailedLoginAttempts()).isZero();
        }

        @Test
        @DisplayName("La réinitialisation du mot de passe lève le blocage")
        void shouldUnlockOnReset() {
            // Given
            var user = User.registerWithPassword("a@example.com", "{bcrypt}hash", "fr", NOW);
            user.recordFailedLogin(1, Duration.ofMinutes(15), NOW);

            // When
            user.resetPassword("{bcrypt}nouveau", NOW);

            // Then
            assertThat(user.isLockedAt(NOW)).isFalse();
            assertThat(user.getPasswordHash()).isEqualTo("{bcrypt}nouveau");
            assertThat(user.isEmailVerified()).isTrue();
        }
    }
}
