package com.scope.energy.internal;

import com.scope.energy.internal.Readings.DayTotal;
import com.scope.energy.internal.Readings.Load;
import com.scope.energy.internal.Readings.Peak;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Component;

/**
 * Lit les mesures qui manquent, de la plus récente à la plus ancienne et une requête après
 * l'autre. La première fois, une dizaine de requêtes remontent l'historique ; ensuite, trois
 * suffisent chaque jour.
 */
@Component
class ReadingImporter {

    /** Tranches de consommation quotidienne, en jours : courtes d'abord, pour un contrat récent. */
    private static final int[] DAY_CHUNKS = {30, 150, 180, 180};
    /** Tranches de courbe de charge : Enedis en limite la lecture à sept jours. */
    private static final int[] LOAD_CHUNKS = {7, 7, 7, 7};
    private static final int[] PEAK_CHUNKS = {30};

    private final ConsoApiClient client;

    ReadingImporter(ConsoApiClient client) {
        this.client = client;
    }

    /**
     * Mesures obtenues.
     *
     * @param failure raison si même la consommation récente n'a pas pu être lue
     */
    record Import(List<DayTotal> days, List<Peak> peaks, List<Load> loads, @Nullable EnergyFailure failure) {
    }

    /** Lecture d'un type de mesure sur une période, fin exclue. */
    private interface Reader<T> {
        List<T> read(LocalDate from, LocalDate to);
    }

    /**
     * @param lastDay dernière consommation déjà connue
     * @param lastLoadDay dernière courbe de charge déjà connue
     * @param today jour en cours, pas encore mesuré
     */
    Import read(String token, String pointId, @Nullable LocalDate lastDay, @Nullable LocalDate lastLoadDay,
            LocalDate today) {
        var days = new ArrayList<DayTotal>();
        var failure = collect(days, DAY_CHUNKS, lastDay, today, (from, to) -> client.days(token, pointId, from, to));
        if (failure != null && failure != EnergyFailure.NO_DATA) {
            return new Import(days, List.of(), List.of(), failure);
        }
        // Sans consentement à la courbe de charge, le reste fonctionne : son absence n'est pas une erreur.
        var loads = new ArrayList<Load>();
        collect(loads, LOAD_CHUNKS, lastLoadDay, today, (from, to) -> client.loads(token, pointId, from, to));
        var peaks = new ArrayList<Peak>();
        if (failure == null) {
            collect(peaks, PEAK_CHUNKS, lastDay, today, (from, to) -> client.peaks(token, pointId, from, to));
        }
        return new Import(days, peaks, loads, failure);
    }

    /**
     * Remplit {@code result} tranche par tranche et s'arrête au premier refus : plus loin, il n'y a
     * plus d'historique.
     *
     * @return raison de l'échec de la première tranche, la plus récente
     */
    private static <T> @Nullable EnergyFailure collect(List<T> result, int[] chunks, @Nullable LocalDate known,
            LocalDate today, Reader<T> reader) {
        var to = today;
        for (int size : chunks) {
            var from = to.minusDays(size);
            if (known != null && !from.isAfter(known)) {
                from = known.plusDays(1);
            }
            if (!from.isBefore(to)) {
                return null;
            }
            try {
                result.addAll(reader.read(from, to));
            } catch (EnergyException e) {
                return to.equals(today) ? e.failure() : null;
            }
            to = from;
        }
        return null;
    }
}
