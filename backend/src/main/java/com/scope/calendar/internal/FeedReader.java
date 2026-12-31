package com.scope.calendar.internal;

import biweekly.Biweekly;
import biweekly.ICalendar;
import biweekly.component.VEvent;
import biweekly.property.TextProperty;
import biweekly.util.Frequency;
import biweekly.util.ICalDate;
import java.time.DateTimeException;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TimeZone;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.util.HtmlUtils;

/**
 * Transforme un contenu iCalendar en événements d'une période : répétitions, exceptions,
 * occurrences déplacées ou annulées, fuseaux et journées entières.
 */
@Component
class FeedReader {

    private static final Logger LOG = LoggerFactory.getLogger(FeedReader.class);

    /** Garde-fou contre un calendrier démesuré. */
    private static final int MAX_EVENTS = 5000;

    /**
     * Événements qui touchent une période.
     *
     * @param sourceId calendrier d'origine
     * @param content contenu iCalendar
     * @param from premier jour
     * @param to dernier jour inclus
     * @param zone fuseau de l'utilisateur, qui décide aussi des heures sans fuseau
     * @return événements, sans ordre garanti
     */
    List<CalendarEvent> read(UUID sourceId, String content, LocalDate from, LocalDate to, ZoneId zone) {
        var window = new Window(sourceId, from, to, zone);
        List<CalendarEvent> result = new ArrayList<>();
        for (var calendar : Biweekly.parse(content).defaultTimezone(TimeZone.getTimeZone(zone)).all()) {
            var moved = movedOccurrences(calendar);
            for (var event : calendar.getEvents()) {
                if (event.getDateStart() == null || event.getDateStart().getValue() == null || isCancelled(event)) {
                    continue;
                }
                try {
                    collect(calendar, event, moved.getOrDefault(uidOf(event), Set.of()), window, result);
                } catch (IllegalArgumentException | IllegalStateException | ArithmeticException
                        | DateTimeException e) {
                    // Un événement mal formé ne doit pas cacher les autres.
                    LOG.debug("Événement ignoré ({})", e.getClass().getSimpleName());
                }
                if (result.size() >= MAX_EVENTS) {
                    return result;
                }
            }
        }
        return result;
    }

    /**
     * Période demandée.
     *
     * @param sourceId calendrier lu
     */
    private record Window(UUID sourceId, LocalDate from, LocalDate to, ZoneId zone) {

        Instant start() {
            return from.atStartOfDay(zone).toInstant();
        }

        Instant end() {
            return to.plusDays(1).atStartOfDay(zone).toInstant();
        }
    }

    /** Occurrences remplacées par un événement à part (déplacées, modifiées ou annulées), par série. */
    private static Map<String, Set<Instant>> movedOccurrences(ICalendar calendar) {
        Map<String, Set<Instant>> moved = new HashMap<>();
        for (var event : calendar.getEvents()) {
            if (event.getRecurrenceId() != null && event.getRecurrenceId().getValue() != null) {
                moved.computeIfAbsent(uidOf(event), uid -> new HashSet<>())
                        .add(event.getRecurrenceId().getValue().toInstant());
            }
        }
        return moved;
    }

    private static void collect(ICalendar calendar, VEvent event, Set<Instant> moved, Window window,
            List<CalendarEvent> result) {
        var start = event.getDateStart().getValue();
        var length = lengthOf(event, start);
        if (!isRepeated(event)) {
            add(event, start.toInstant(), length, start.hasTime(), window, result);
            return;
        }
        var assigned = calendar.getTimezoneInfo().getTimezone(event.getDateStart());
        var occurrences = event.getDateIterator(
                assigned == null ? TimeZone.getTimeZone(window.zone()) : assigned.getTimeZone());
        // Un jour de marge couvre une occurrence commencée avant la période et les changements d'heure.
        occurrences.advanceTo(Date.from(window.start().minus(length).minus(1, ChronoUnit.DAYS)));
        while (occurrences.hasNext() && result.size() < MAX_EVENTS) {
            var occurrence = occurrences.next().toInstant();
            if (!occurrence.isBefore(window.end())) {
                return;
            }
            if (!moved.contains(occurrence)) {
                add(event, occurrence, length, start.hasTime(), window, result);
            }
        }
    }

    /** Ajoute l'occurrence si elle touche la période. */
    private static void add(VEvent event, Instant start, Duration length, boolean timed, Window window,
            List<CalendarEvent> result) {
        var zone = timed ? window.zone() : dateZone();
        var firstDay = LocalDate.ofInstant(start, zone);
        var end = start.plus(length);
        // Une fin à minuit pile n'occupe pas le jour suivant.
        var lastDay = timed
                ? LocalDate.ofInstant(length.isZero() ? end : end.minusNanos(1), zone)
                : firstDay.plusDays(length.toDays() - 1);
        if (firstDay.isAfter(window.to()) || lastDay.isBefore(window.from())) {
            return;
        }
        result.add(new CalendarEvent(uidOf(event) + "@" + start, window.sourceId(), textOf(event.getSummary()),
                textOf(event.getLocation()), plainText(textOf(event.getDescription())), !timed,
                timed ? start : null, timed ? end : null, firstDay, lastDay));
    }

    /** Fuseau dans lequel la bibliothèque place une date sans heure : celui du serveur, et non le nôtre. */
    private static ZoneId dateZone() {
        return ZoneId.systemDefault();
    }

    /** Durée de l'événement ; une journée entière se compte en jours, même au changement d'heure. */
    private static Duration lengthOf(VEvent event, ICalDate start) {
        var length = Duration.ZERO;
        if (event.getDateEnd() != null && event.getDateEnd().getValue() != null) {
            var end = event.getDateEnd().getValue().toInstant();
            length = start.hasTime()
                    ? Duration.between(start.toInstant(), end)
                    : Duration.ofDays(ChronoUnit.DAYS.between(LocalDate.ofInstant(start.toInstant(), dateZone()),
                            LocalDate.ofInstant(end, dateZone())));
        } else if (event.getDuration() != null && event.getDuration().getValue() != null) {
            length = Duration.ofMillis(event.getDuration().getValue().toMillis());
        }
        if (!start.hasTime()) {
            return Duration.ofDays(Math.max(1, length.toDays()));
        }
        return length.isNegative() ? Duration.ZERO : length;
    }

    /**
     * Vrai si l'événement se répète. Les répétitions à l'heure, à la minute ou à la seconde ne
     * sont pas suivies : aucun agenda n'en propose et leur calcul pourrait bloquer le serveur.
     */
    private static boolean isRepeated(VEvent event) {
        var rule = event.getRecurrenceRule();
        if (rule == null || rule.getValue() == null) {
            return !event.getRecurrenceDates().isEmpty();
        }
        var frequency = rule.getValue().getFrequency();
        return frequency != null && frequency != Frequency.SECONDLY && frequency != Frequency.MINUTELY
                && frequency != Frequency.HOURLY;
    }

    private static boolean isCancelled(VEvent event) {
        return event.getStatus() != null && event.getStatus().isCancelled();
    }

    private static String uidOf(VEvent event) {
        return event.getUid() == null ? "" : String.valueOf(event.getUid().getValue());
    }

    private static @Nullable String textOf(@Nullable TextProperty property) {
        var value = property == null ? null : property.getValue();
        return value == null || value.isBlank() ? null : value.strip();
    }

    /** Google met parfois du HTML dans les notes : seul le texte est gardé. */
    private static @Nullable String plainText(@Nullable String text) {
        if (text == null) {
            return null;
        }
        var plain = HtmlUtils.htmlUnescape(text.replaceAll("(?i)<br\\s*/?>|</p>|</li>", "\n")
                .replaceAll("</?[a-zA-Z][^<>]*>", "")).strip();
        return plain.isEmpty() ? null : plain;
    }
}
