package com.scope.shortcuts.internal;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/** Accès aux raccourcis, toujours filtré par propriétaire. */
interface ShortcutRepository extends JpaRepository<Shortcut, UUID> {

    List<Shortcut> findByOwnerIdOrderByPosition(UUID ownerId);

    Optional<Shortcut> findByIdAndOwnerId(UUID id, UUID ownerId);
}
