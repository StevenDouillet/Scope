package com.scope.identity.internal.infrastructure;

import com.scope.identity.internal.application.InvalidGoogleTokenException;
import com.scope.identity.internal.security.TestJwtKeys;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.function.Consumer;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("Vérification des ID tokens Google")
class GoogleIdTokenVerifierTest {

    private static final Instant NOW = Instant.parse("2026-12-14T10:00:00Z");
    private static final String CLIENT_ID = "scope-web.apps.googleusercontent.com";
    private static final String NONCE = "nonce-123";

    private final TestJwtKeys keys = new TestJwtKeys();
    private final GoogleIdTokenVerifier verifier =
            new GoogleIdTokenVerifier(keys.decoder(), List.of(CLIENT_ID), Clock.fixed(NOW, ZoneOffset.UTC));

    private String googleToken(Consumer<JwtClaimsSet.Builder> customizer) {
        var claims = JwtClaimsSet.builder()
                .issuer("https://accounts.google.com")
                .audience(List.of(CLIENT_ID))
                .subject("1234567890")
                .issuedAt(NOW.minusSeconds(10))
                .expiresAt(NOW.plusSeconds(3600))
                .claim("email", "steven@example.com")
                .claim("email_verified", true)
                .claim("given_name", "Steven")
                .claim("nonce", NONCE);
        customizer.accept(claims);
        return keys.sign(claims.build());
    }

    @Nested
    @DisplayName("Jeton valide")
    class ValidToken {

        @Test
        @DisplayName("Extrait l'identité Google")
        void shouldExtractIdentity() {
            // When
            var identity = verifier.verify(googleToken(c -> { }), NONCE);

            // Then
            assertThat(identity.subject()).isEqualTo("1234567890");
            assertThat(identity.email()).isEqualTo("steven@example.com");
            assertThat(identity.givenName()).isEqualTo("Steven");
        }

        @Test
        @DisplayName("Accepte l'émetteur sans schéma https")
        void shouldAcceptBareIssuer() {
            assertThat(verifier.verify(googleToken(c -> c.issuer("accounts.google.com")), NONCE)).isNotNull();
        }
    }

    @Nested
    @DisplayName("Jeton refusé")
    class RejectedToken {

        @Test
        @DisplayName("Refuse un jeton destiné à une autre application")
        void shouldRejectOtherAudience() {
            var token = googleToken(c -> c.audience(List.of("autre-app")));
            assertThatThrownBy(() -> verifier.verify(token, NONCE)).isInstanceOf(InvalidGoogleTokenException.class);
        }

        @Test
        @DisplayName("Refuse un émetteur qui n'est pas Google")
        void shouldRejectOtherIssuer() {
            var token = googleToken(c -> c.issuer("https://evil.example"));
            assertThatThrownBy(() -> verifier.verify(token, NONCE)).isInstanceOf(InvalidGoogleTokenException.class);
        }

        @Test
        @DisplayName("Refuse un jeton expiré")
        void shouldRejectExpiredToken() {
            var token = googleToken(c -> c.issuedAt(NOW.minusSeconds(7200)).expiresAt(NOW.minusSeconds(3600)));
            assertThatThrownBy(() -> verifier.verify(token, NONCE)).isInstanceOf(InvalidGoogleTokenException.class);
        }

        @Test
        @DisplayName("Refuse une adresse e-mail non vérifiée")
        void shouldRejectUnverifiedEmail() {
            var token = googleToken(c -> c.claim("email_verified", false));
            assertThatThrownBy(() -> verifier.verify(token, NONCE)).isInstanceOf(InvalidGoogleTokenException.class);
        }

        @Test
        @DisplayName("Refuse un nonce différent (rejeu)")
        void shouldRejectNonceMismatch() {
            var token = googleToken(c -> { });
            assertThatThrownBy(() -> verifier.verify(token, "autre-nonce"))
                    .isInstanceOf(InvalidGoogleTokenException.class);
        }

        @Test
        @DisplayName("Refuse un jeton signé par une autre clé")
        void shouldRejectForeignSignature() {
            var token = new TestJwtKeys().sign(JwtClaimsSet.builder()
                    .issuer("https://accounts.google.com").audience(List.of(CLIENT_ID)).subject("x")
                    .issuedAt(NOW).expiresAt(NOW.plusSeconds(60))
                    .claim("email_verified", true).claim("nonce", NONCE).build());
            assertThatThrownBy(() -> verifier.verify(token, NONCE)).isInstanceOf(InvalidGoogleTokenException.class);
        }

        @Test
        @DisplayName("Refuse tout jeton quand aucun client ID n'est configuré")
        void shouldRejectWhenNoClientConfigured() {
            var unconfigured = new GoogleIdTokenVerifier(keys.decoder(), List.of(), Clock.fixed(NOW, ZoneOffset.UTC));
            assertThatThrownBy(() -> unconfigured.verify(googleToken(c -> { }), NONCE))
                    .isInstanceOf(InvalidGoogleTokenException.class);
        }
    }
}
