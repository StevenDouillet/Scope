package com.scope.calendar.internal;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/** Contenus des calendriers ; le propriétaire est vérifié sur leur description. */
interface CalendarFeedRepository extends JpaRepository<CalendarFeed, UUID> {
}
