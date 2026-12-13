package com.scope.workitems;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.repository.NoRepositoryBean;

/**
 * Requêtes communes aux dépôts des trois types d'éléments.
 * Toutes filtrent par propriétaire : aucune ne permet de lire les données d'autrui.
 *
 * @param <E> entité concrète
 */
@NoRepositoryBean
public interface WorkItemRepository<E extends WorkItemEntity> extends JpaRepository<E, UUID> {

    /** Tous les éléments de l'utilisateur. */
    List<E> findByOwnerId(UUID ownerId);

    /** L'élément, seulement s'il appartient à l'utilisateur. */
    Optional<E> findByIdAndOwnerId(UUID id, UUID ownerId);

    /** Éléments de l'utilisateur dont l'échéance tombe au plus tard le {@code until}. */
    List<E> findByOwnerIdAndDeadlineLessThanEqual(UUID ownerId, LocalDate until);
}
