package com.scope.identity.internal.infrastructure;

import com.scope.identity.internal.domain.EmailToken;
import com.scope.identity.internal.domain.EmailTokenPurpose;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Accès aux jetons des liens envoyés par e-mail. Interne au module {@code identity}. */
public interface EmailTokenRepository extends JpaRepository<EmailToken, UUID> {

    /**
     * @param tokenHash hachage SHA-256 hexadécimal de la valeur reçue dans le lien
     * @return le jeton correspondant, utilisé ou non
     */
    Optional<EmailToken> findByTokenHash(String tokenHash);

    /**
     * Sert à limiter les envois : un seul lien de chaque usage par intervalle.
     *
     * @param userId destinataire
     * @param purpose usage du lien
     * @param after instant à partir duquel un envoi compte
     * @return vrai si un lien de cet usage a été émis après cet instant
     */
    boolean existsByUserIdAndPurposeAndCreatedAtAfter(UUID userId, EmailTokenPurpose purpose, Instant after);

    /**
     * Invalide les liens encore utilisables d'un usage donné, avant d'en émettre un
     * nouveau ou après en avoir utilisé un.
     *
     * @param userId destinataire
     * @param purpose usage des liens à invalider
     * @param now instant d'invalidation
     * @return nombre de liens invalidés
     */
    @Modifying
    @Query("""
            update EmailToken t set t.usedAt = :now
            where t.userId = :userId and t.purpose = :purpose and t.usedAt is null""")
    int invalidateActive(@Param("userId") UUID userId, @Param("purpose") EmailTokenPurpose purpose,
            @Param("now") Instant now);
}
