package com.scope.files.internal;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

/** Descriptions des fichiers, toujours filtrées par propriétaire. */
interface FileRepository extends JpaRepository<FileEntity, UUID> {

    Optional<FileEntity> findByIdAndOwnerId(UUID id, UUID ownerId);

    List<FileEntity> findByOwnerIdAndIdIn(UUID ownerId, Collection<UUID> ids);

    /** Place occupée par un utilisateur, en octets. */
    @Query("select coalesce(sum(f.sizeBytes), 0) from FileEntity f where f.ownerId = :ownerId")
    long usedBytes(UUID ownerId);
}
