package com.scope.identity.internal.infrastructure;

import com.scope.identity.internal.domain.RefreshToken;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Accès aux refresh tokens. Interne au module {@code identity}. */
public interface RefreshTokenRepository extends JpaRepository<RefreshToken, UUID> {

    /**
     * @param tokenHash hachage SHA-256 hexadécimal de la valeur présentée par le client
     * @return le jeton correspondant, révoqué ou non
     */
    Optional<RefreshToken> findByTokenHash(String tokenHash);

    /**
     * Révoque d'un coup tous les jetons encore actifs d'un utilisateur.
     * Utilisé quand la réutilisation d'un jeton révoqué trahit un vol.
     *
     * @param userId utilisateur concerné
     * @param now instant de révocation
     * @return nombre de jetons révoqués
     */
    @Modifying
    @Query("update RefreshToken t set t.revokedAt = :now where t.userId = :userId and t.revokedAt is null")
    int revokeAllActiveForUser(@Param("userId") UUID userId, @Param("now") Instant now);
}
