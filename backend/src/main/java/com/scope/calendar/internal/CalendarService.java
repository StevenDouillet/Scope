package com.scope.calendar.internal;

import com.scope.calendar.internal.CalendarDtos.NewSource;
import com.scope.calendar.internal.CalendarDtos.SourceChanges;
import com.scope.calendar.internal.CalendarDtos.SourceView;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionOperations;

/**
 * Calendriers suivis et leurs événements.
 *
 * <p>Les lectures réseau se font toujours hors transaction : un calendrier lent ne retient pas
 * de connexion à la base.</p>
 */
@Service
class CalendarService {

    /** Calendriers par utilisateur. */
    static final int MAX_SOURCES = 20;
    /** Plus longue période lisible en une fois. */
    static final int MAX_DAYS = 400;
    /** Âge à partir duquel un calendrier est relu à l'ouverture d'une page. */
    static final Duration STALE_AFTER = Duration.ofMinutes(15);
    /** Délai minimal entre deux lectures demandées à la main, pour ménager Google et Apple. */
    static final Duration FORCED_AFTER = Duration.ofSeconds(30);

    private final CalendarSourceRepository sources;
    private final CalendarFeedRepository feeds;
    private final FeedClient client;
    private final FeedReader reader;
    private final TransactionOperations transactions;
    private final Clock clock;

    CalendarService(CalendarSourceRepository sources, CalendarFeedRepository feeds, FeedClient client,
            FeedReader reader, TransactionOperations transactions, Clock clock) {
        this.sources = sources;
        this.feeds = feeds;
        this.client = client;
        this.reader = reader;
        this.transactions = transactions;
        this.clock = clock;
    }

    /** Calendriers de l'utilisateur, dans l'ordre d'ajout. */
    List<SourceView> sources(UUID ownerId) {
        return sources.findByOwnerIdOrderByCreatedAt(ownerId).stream().map(SourceView::of).toList();
    }

    /**
     * Suit un nouveau calendrier. Il est lu aussitôt : un lien qui ne marche pas est refusé.
     *
     * @throws FeedException si le calendrier n'est pas lisible
     * @throws IllegalArgumentException si l'utilisateur en suit déjà trop
     */
    SourceView add(UUID ownerId, NewSource draft) {
        if (sources.countByOwnerId(ownerId) >= MAX_SOURCES) {
            throw new IllegalArgumentException("Tu suis déjà " + MAX_SOURCES + " calendriers.");
        }
        var url = FeedLinks.parse(draft.url());
        var content = client.fetch(url);
        var source = new CalendarSource(ownerId, draft.name(), draft.color(), url, clock.instant());
        transactions.executeWithoutResult(status -> {
            sources.saveAndFlush(source);
            feeds.save(new CalendarFeed(source.getId(), content));
        });
        return SourceView.of(source);
    }

    /** Change le nom, la couleur ou l'affichage d'un calendrier. */
    SourceView change(UUID ownerId, UUID id, SourceChanges changes) {
        var source = require(ownerId, id);
        source.update(changes.name(), changes.color(), changes.visible());
        return SourceView.of(sources.save(source));
    }

    /** Arrête de suivre un calendrier ; le calendrier d'origine n'est pas touché. */
    void remove(UUID ownerId, UUID id) {
        sources.delete(require(ownerId, id));
    }

    /**
     * Relit les calendriers qui datent un peu, l'un après l'autre. Un échec est noté sur le
     * calendrier concerné, qui garde ses derniers événements connus.
     *
     * @param forced vrai si l'utilisateur l'a demandé : même un calendrier récent est relu
     * @return calendriers à jour
     */
    List<SourceView> sync(UUID ownerId, boolean forced) {
        var limit = clock.instant().minus(forced ? FORCED_AFTER : STALE_AFTER);
        sources.findByOwnerIdOrderByCreatedAt(ownerId).stream()
                .filter(source -> !source.getAttemptedAt().isAfter(limit))
                .forEach(this::refresh);
        return sources(ownerId);
    }

    private void refresh(CalendarSource source) {
        try {
            var content = client.fetch(source.getUrl());
            store(source, current -> {
                current.succeeded(clock.instant());
                feeds.save(new CalendarFeed(current.getId(), content));
            });
        } catch (FeedException e) {
            store(source, current -> current.failed(e.failure(), clock.instant()));
        }
    }

    /** Enregistre le résultat d'une lecture, sauf si le calendrier a été retiré entre-temps. */
    private void store(CalendarSource source, Consumer<CalendarSource> change) {
        transactions.executeWithoutResult(status ->
                sources.findByIdAndOwnerId(source.getId(), source.getOwnerId()).ifPresent(change));
    }

    /**
     * Événements des calendriers affichés, sur une période.
     *
     * @param from premier jour
     * @param to dernier jour inclus
     * @param zone fuseau de l'utilisateur
     * @throws IllegalArgumentException si la période est inversée ou trop longue
     */
    List<CalendarEvent> events(UUID ownerId, LocalDate from, LocalDate to, ZoneId zone) {
        if (to.isBefore(from) || ChronoUnit.DAYS.between(from, to) > MAX_DAYS) {
            throw new IllegalArgumentException("Période de " + MAX_DAYS + " jours au plus.");
        }
        var shown = sources.findByOwnerIdOrderByCreatedAt(ownerId).stream()
                .filter(CalendarSource::isVisible)
                .map(CalendarSource::getId)
                .toList();
        return feeds.findAllById(shown).stream()
                .flatMap(feed -> reader.read(feed.getSourceId(), feed.getContent(), from, to, zone).stream())
                .sorted(CalendarEvent.BY_START)
                .toList();
    }

    private CalendarSource require(UUID ownerId, UUID id) {
        return sources.findByIdAndOwnerId(id, ownerId).orElseThrow(() -> new CalendarSourceNotFoundException(id));
    }
}
