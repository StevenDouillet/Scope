package com.scope.energy.internal;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.transaction.annotation.Transactional;

/** Compteurs, un par utilisateur. */
interface EnergyMeterRepository extends JpaRepository<EnergyMeter, UUID> {

    Optional<EnergyMeter> findByOwnerId(UUID ownerId);

    /**
     * Réserve la prochaine lecture : deux pages ouvertes en même temps n'en font qu'une.
     *
     * @return 1 si la lecture revient à l'appelant, 0 si une autre a commencé depuis {@code seen}
     */
    @Transactional
    @Modifying(clearAutomatically = true)
    @Query("update EnergyMeter m set m.attemptedAt = :now where m.id = :id and m.attemptedAt = :seen")
    int claim(UUID id, Instant seen, Instant now);
}
