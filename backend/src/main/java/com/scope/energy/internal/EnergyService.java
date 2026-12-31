package com.scope.energy.internal;

import com.scope.energy.internal.EnergyDtos.MeterView;
import com.scope.energy.internal.EnergyDtos.Status;
import com.scope.energy.internal.ReadingImporter.Import;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionOperations;

/**
 * Compteur de l'utilisateur et rapports de consommation.
 *
 * <p>Les lectures réseau se font hors transaction. Elles sont rares : Enedis publie une fois par
 * jour, et Conso API bloque les adresses trop insistantes.</p>
 */
@Service
class EnergyService {

    /** Heure à partir de laquelle Enedis a publié la veille. */
    static final LocalTime PUBLISHED_AT = LocalTime.of(8, 0);
    /** Attente avant un nouvel essai si la veille n'est pas encore publiée. */
    static final Duration RETRY_AFTER = Duration.ofHours(2);

    private final EnergyMeterRepository meters;
    private final ReadingStore readings;
    private final ReadingImporter importer;
    private final TransactionOperations transactions;
    private final Clock clock;

    EnergyService(EnergyMeterRepository meters, ReadingStore readings, ReadingImporter importer,
            TransactionOperations transactions, Clock clock) {
        this.meters = meters;
        this.readings = readings;
        this.importer = importer;
        this.transactions = transactions;
        this.clock = clock;
    }

    /** Compteur relié et état de sa dernière lecture. */
    Status status(UUID ownerId) {
        return new Status(meters.findByOwnerId(ownerId).map(this::view).orElse(null));
    }

    /**
     * Relie un compteur, ou remplace son jeton, puis importe l'historique. Le même compteur garde
     * ses mesures ; un autre compteur les remplace.
     *
     * @throws EnergyException si le jeton est refusé ; les autres problèmes, souvent passagers,
     *     sont notés sur le compteur
     */
    Status connect(UUID ownerId, String pasted) {
        var token = pasted.strip();
        var access = AccessToken.parse(token);
        if (!access.expiresAt().isAfter(clock.instant())) {
            throw new EnergyException(EnergyFailure.INVALID_TOKEN);
        }
        var known = meters.findByOwnerId(ownerId)
                .filter(meter -> meter.getPointId().equals(access.pointId()))
                .orElse(null);
        var imported = importer.read(token, access.pointId(),
                known == null ? null : readings.lastDay(known.getId()),
                known == null ? null : readings.lastLoadDay(known.getId()), today());
        if (imported.failure() == EnergyFailure.INVALID_TOKEN) {
            throw new EnergyException(EnergyFailure.INVALID_TOKEN);
        }
        transactions.executeWithoutResult(status -> {
            var current = meters.findByOwnerId(ownerId).orElse(null);
            if (current != null && !current.getPointId().equals(access.pointId())) {
                meters.delete(current);
                meters.flush();
                current = null;
            }
            var meter = current == null ? new EnergyMeter(ownerId, access.pointId(), token, clock.instant()) : current;
            meter.replaceToken(token);
            store(meter, imported);
        });
        return status(ownerId);
    }

    /**
     * Lit les mesures publiées depuis la dernière fois, si c'est utile : une fois par jour à partir
     * de 8 h, puis toutes les deux heures tant que la veille manque.
     */
    Status sync(UUID ownerId) {
        var meter = meters.findByOwnerId(ownerId).orElse(null);
        if (meter == null) {
            return new Status(null);
        }
        var lastDay = readings.lastDay(meter.getId());
        if (isDue(meter, lastDay) && meters.claim(meter.getId(), meter.getAttemptedAt(), clock.instant()) == 1) {
            var imported = importer.read(meter.getToken(), meter.getPointId(), lastDay,
                    readings.lastLoadDay(meter.getId()), today());
            // Compteur retiré ou jeton remplacé pendant la lecture : le résultat ne le concerne plus.
            transactions.executeWithoutResult(status -> meters.findById(meter.getId())
                    .filter(current -> current.getToken().equals(meter.getToken()))
                    .ifPresent(current -> store(current, imported)));
        }
        return status(ownerId);
    }

    private boolean isDue(EnergyMeter meter, @Nullable LocalDate lastDay) {
        var now = clock.instant();
        var publication = today().atTime(PUBLISHED_AT).atZone(Readings.ZONE).toInstant();
        if (now.isBefore(publication)) {
            return false;
        }
        var attempted = meter.getAttemptedAt();
        if (attempted.isBefore(publication)) {
            return true;
        }
        var failure = meter.getFailure();
        var missing = lastDay == null || lastDay.isBefore(today().minusDays(1));
        return missing && (failure == null || failure.isTemporary()) && !attempted.plus(RETRY_AFTER).isAfter(now);
    }

    /** Un compteur déjà connu dont la veille tarde un peu n'est pas en échec. */
    private void store(EnergyMeter meter, Import imported) {
        var late = imported.failure() == EnergyFailure.NO_DATA && readings.lastDay(meter.getId()) != null;
        meter.attempted(clock.instant(), late ? null : imported.failure());
        meters.saveAndFlush(meter);
        readings.saveDays(meter.getId(), imported.days());
        readings.savePeaks(meter.getId(), imported.peaks());
        readings.saveLoads(meter.getId(), imported.loads());
    }

    /**
     * Enregistre le tarif qui sert à estimer les coûts.
     *
     * @throws IllegalArgumentException si le prix et les plages creuses ne vont pas ensemble
     */
    Status changeTariff(UUID ownerId, Tariff tariff) {
        if (!tariff.isConsistent()) {
            throw new IllegalArgumentException("Tarif incohérent");
        }
        var meter = require(ownerId);
        meter.changeTariff(tariff);
        meters.save(meter);
        return status(ownerId);
    }

    /** Oublie le compteur, son jeton et toutes ses mesures. */
    void disconnect(UUID ownerId) {
        meters.delete(require(ownerId));
    }

    /**
     * Consommation d'une période.
     *
     * @param date un jour de la période ; par défaut, le dernier jour connu
     */
    EnergyReport report(UUID ownerId, Period period, @Nullable LocalDate date) {
        var meter = require(ownerId);
        var id = meter.getId();
        var day = date != null ? date : readings.lastDay(id);
        var from = period.startOf(day != null ? day : today().minusDays(1));
        var end = period.shift(from, 1);
        var data = new EnergyReport.Data(readings.days(id, from, end),
                readings.days(id, period.shift(from, -1), from), readings.loads(id, from, end),
                readings.highestPeak(id, from, end), today());
        return EnergyReport.of(period, from, data, meter.tariff());
    }

    private MeterView view(EnergyMeter meter) {
        var id = meter.getId();
        var pointId = meter.getPointId();
        var failure = meter.getFailure();
        return new MeterView(pointId.substring(pointId.length() - 4), accessUntil(meter), readings.firstDay(id),
                readings.lastDay(id), readings.lastLoadDay(id), meter.tariff(),
                failure == null ? null : failure.message());
    }

    private static Instant accessUntil(EnergyMeter meter) {
        return AccessToken.parse(meter.getToken()).expiresAt();
    }

    private LocalDate today() {
        return LocalDate.ofInstant(clock.instant(), Readings.ZONE);
    }

    private EnergyMeter require(UUID ownerId) {
        return meters.findByOwnerId(ownerId).orElseThrow(MeterNotFoundException::new);
    }
}
