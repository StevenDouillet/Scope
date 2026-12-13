package com.scope.persistence;

import com.scope.identity.internal.domain.RefreshToken;
import com.scope.identity.internal.domain.User;
import com.scope.identity.internal.infrastructure.RefreshTokenRepository;
import com.scope.identity.internal.infrastructure.UserRepository;
import java.time.Instant;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import static org.assertj.core.api.Assertions.assertThat;

/** Requêtes des refresh tokens sur un vrai PostgreSQL (ignoré sans Docker). */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Testcontainers(disabledWithoutDocker = true)
@DisplayName("Persistance des refresh tokens")
class RefreshTokenPersistenceTest {

    @Container
    @ServiceConnection
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:18-alpine");

    private static final Instant NOW = Instant.parse("2026-12-14T10:00:00Z");

    @Autowired
    private UserRepository users;
    @Autowired
    private RefreshTokenRepository refreshTokens;
    @Autowired
    private TestEntityManager entityManager;

    @Nested
    @DisplayName("Révocation de toutes les sessions")
    class RevokeAll {

        @Test
        @DisplayName("Révoque seulement les jetons actifs de l'utilisateur visé")
        void shouldRevokeOnlyActiveTokensOfUser() {
            // Given
            var steven = users.save(User.register("sub-1", "steven@example.com", "Steven", NOW));
            var other = users.save(User.register("sub-2", "autre@example.com", null, NOW));
            refreshTokens.save(RefreshToken.issue(steven.getId(), "a".repeat(64), NOW, NOW.plusSeconds(60)));
            refreshTokens.save(RefreshToken.issue(steven.getId(), "b".repeat(64), NOW, NOW.plusSeconds(60)));
            var othersToken = refreshTokens.save(RefreshToken.issue(other.getId(), "c".repeat(64), NOW, NOW.plusSeconds(60)));
            entityManager.flush();

            // When
            int revoked = refreshTokens.revokeAllActiveForUser(steven.getId(), NOW);
            entityManager.clear();

            // Then
            assertThat(revoked).isEqualTo(2);
            assertThat(refreshTokens.findById(othersToken.getId())).get()
                    .extracting(RefreshToken::isRevoked).isEqualTo(false);
        }
    }
}
