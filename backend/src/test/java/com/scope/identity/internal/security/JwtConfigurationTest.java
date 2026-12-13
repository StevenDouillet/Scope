package com.scope.identity.internal.security;

import com.scope.identity.internal.application.AccessTokenIssuer;
import com.scope.identity.internal.domain.User;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtValidationException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("Jetons d'accès de Scope")
class JwtConfigurationTest {

    private static final Instant NOW = Instant.parse("2026-12-14T10:00:00Z");

    private final JwtConfiguration configuration = new JwtConfiguration();
    private final AuthProperties properties = new AuthProperties(
            List.of(), List.of(), "scope", Duration.ofMinutes(15), Duration.ofDays(30),
            new AuthProperties.Jwt(null, null, true));
    private final JwtConfiguration.SigningKeys keys = configuration.signingKeys(properties);
    private final AccessTokenIssuer issuer = new AccessTokenIssuer(configuration.jwtEncoder(keys), properties);
    private final User user = User.register("google-sub", "steven@example.com", "Steven", NOW);

    private org.springframework.security.oauth2.jwt.JwtDecoder decoderAt(Instant instant) {
        return configuration.jwtDecoder(keys, properties, Clock.fixed(instant, ZoneOffset.UTC));
    }

    @Nested
    @DisplayName("Émission puis vérification")
    class RoundTrip {

        @Test
        @DisplayName("Un jeton émis est accepté et porte l'identifiant de l'utilisateur")
        void shouldAcceptIssuedToken() {
            // Given
            var token = issuer.issue(user, NOW);

            // When
            var jwt = decoderAt(NOW.plusSeconds(60)).decode(token.value());

            // Then
            assertThat(jwt.getSubject()).isEqualTo(user.getId().toString());
            assertThat(jwt.getClaimAsString("iss")).isEqualTo("scope");
            assertThat(jwt.getClaims()).doesNotContainKey("email");
            assertThat(token.expiresAt()).isEqualTo(NOW.plus(Duration.ofMinutes(15)));
        }

        @Test
        @DisplayName("Refuse un jeton expiré")
        void shouldRejectExpiredToken() {
            // Given
            var token = issuer.issue(user, NOW);

            // When / Then
            assertThatThrownBy(() -> decoderAt(NOW.plus(Duration.ofMinutes(20))).decode(token.value()))
                    .isInstanceOf(JwtValidationException.class);
        }

        @Test
        @DisplayName("Refuse un jeton signé avec une autre clé")
        void shouldRejectForeignSignature() {
            // Given
            var foreign = new TestJwtKeys().sign(JwtClaimsSet.builder()
                    .issuer("scope").subject(user.getId().toString())
                    .issuedAt(NOW).expiresAt(NOW.plusSeconds(900)).build());

            // When / Then
            assertThatThrownBy(() -> decoderAt(NOW).decode(foreign))
                    .isInstanceOf(org.springframework.security.oauth2.jwt.JwtException.class);
        }
    }

    @Nested
    @DisplayName("Clés de signature")
    class SigningKeysTests {

        @Test
        @DisplayName("Exige des clés quand les clés éphémères ne sont pas autorisées")
        void shouldRequireKeysOutsideDev() {
            // Given
            var prod = new AuthProperties(List.of(), List.of(), "scope", Duration.ofMinutes(15), Duration.ofDays(30),
                    new AuthProperties.Jwt("", "", false));

            // When / Then
            assertThatThrownBy(() -> configuration.signingKeys(prod))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("JWT_PRIVATE_KEY");
        }
    }
}
