package com.scope.calendar.internal;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/**
 * Événement affichable ; une série répétée en donne un par occurrence.
 *
 * @param id identifiant stable de l'occurrence dans son calendrier
 * @param title titre, absent si l'événement n'en a pas
 * @param description notes en texte simple
 * @param allDay journée entière, sans heure
 * @param startsAt début, absent pour une journée entière
 * @param endsAt fin, absente pour une journée entière
 * @param firstDay premier jour, dans le fuseau de l'utilisateur
 * @param lastDay dernier jour inclus, dans le fuseau de l'utilisateur
 */
@Schema(description = "Événement d'un calendrier")
record CalendarEvent(
        String id,
        UUID sourceId,
        @Nullable String title,
        @Nullable String location,
        @Nullable String description,
        boolean allDay,
        @Nullable Instant startsAt,
        @Nullable Instant endsAt,
        LocalDate firstDay,
        LocalDate lastDay) {

    /** Ordre d'affichage : par jour, les journées entières d'abord, puis par heure. */
    static final Comparator<CalendarEvent> BY_START = Comparator.comparing(CalendarEvent::firstDay)
            .thenComparing(CalendarEvent::startsAt, Comparator.nullsFirst(Comparator.naturalOrder()))
            .thenComparing(CalendarEvent::title, Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER))
            .thenComparing(CalendarEvent::id);
}
