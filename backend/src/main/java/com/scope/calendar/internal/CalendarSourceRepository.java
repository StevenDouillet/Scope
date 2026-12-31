package com.scope.calendar.internal;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/** Calendriers suivis, toujours filtrés par propriétaire. */
interface CalendarSourceRepository extends JpaRepository<CalendarSource, UUID> {

    List<CalendarSource> findByOwnerIdOrderByCreatedAt(UUID ownerId);

    Optional<CalendarSource> findByIdAndOwnerId(UUID id, UUID ownerId);

    long countByOwnerId(UUID ownerId);
}
