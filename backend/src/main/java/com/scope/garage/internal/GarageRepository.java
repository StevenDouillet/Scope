package com.scope.garage.internal;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.repository.NoRepositoryBean;

/**
 * Requêtes communes aux dépôts du garage, toutes filtrées par propriétaire.
 *
 * @param <E> entité concrète
 */
@NoRepositoryBean
interface GarageRepository<E> extends JpaRepository<E, UUID> {

    List<E> findByOwnerId(UUID ownerId);

    Optional<E> findByIdAndOwnerId(UUID id, UUID ownerId);

    /**
     * L'élément, s'il appartient à l'utilisateur.
     *
     * @throws GarageItemNotFoundException sinon
     */
    default E require(UUID ownerId, UUID id) {
        return findByIdAndOwnerId(id, ownerId).orElseThrow(() -> new GarageItemNotFoundException(id));
    }
}
