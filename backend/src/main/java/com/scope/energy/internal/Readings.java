package com.scope.energy.internal;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;

/** Mesures du compteur, telles que Scope les conserve. */
final class Readings {

    /** Fuseau des relevés d'Enedis : un jour de consommation va de minuit à minuit, heure de Paris. */
    static final ZoneId ZONE = ZoneId.of("Europe/Paris");

    private Readings() {
    }

    /** Consommation d'un jour, en wattheures. */
    record DayTotal(LocalDate day, long wh) {
    }

    /** Puissance maximale atteinte dans un jour, en voltampères. */
    record Peak(Instant at, int va) {

        LocalDate day() {
            return LocalDate.ofInstant(at, ZONE);
        }
    }

    /** Puissance moyenne, en watts, sur un intervalle. */
    record Load(Instant startsAt, int minutes, int watts) {

        LocalDate day() {
            return LocalDate.ofInstant(startsAt, ZONE);
        }
    }
}
