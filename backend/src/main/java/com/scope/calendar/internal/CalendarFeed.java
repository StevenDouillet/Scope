package com.scope.calendar.internal;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;

/** Contenu iCalendar de la dernière lecture réussie d'un calendrier. */
@Entity
@Table(name = "calendar_feeds")
class CalendarFeed {

    @Id
    @Column(name = "source_id")
    private UUID sourceId;

    @Column(name = "content", nullable = false)
    private String content;

    /** Réservé à JPA. */
    protected CalendarFeed() {
    }

    CalendarFeed(UUID sourceId, String content) {
        this.sourceId = sourceId;
        this.content = content;
    }

    UUID getSourceId() {
        return sourceId;
    }

    String getContent() {
        return content;
    }
}
