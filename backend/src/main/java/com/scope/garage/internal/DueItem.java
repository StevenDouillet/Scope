package com.scope.garage.internal;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/**
 * État d'une échéance à une date donnée : entretien, rappel ou document qui expire.
 *
 * @param source origine de l'échéance
 * @param id échéance ou document d'origine
 * @param vehicleName nom affiché du véhicule
 * @param kind {@link MaintenanceType} ou {@link DocumentKind}, selon l'origine
 * @param title intitulé libre, absent si le type suffit
 * @param level urgence, reports non pris en compte
 * @param dueOn date limite
 * @param remainingDays jours restants, négatif en retard
 * @param dueKm kilométrage limite
 * @param remainingKm kilomètres restants, négatif en retard
 * @param snoozedUntil date de fin du report en cours
 */
@Schema(description = "Échéance d'un véhicule et temps restant")
record DueItem(
        Source source,
        UUID id,
        UUID vehicleId,
        String vehicleName,
        String kind,
        @Nullable String title,
        AlertLevel level,
        @Nullable LocalDate dueOn,
        @Nullable Long remainingDays,
        @Nullable Integer dueKm,
        @Nullable Integer remainingKm,
        boolean recurring,
        @Nullable LocalDate snoozedUntil) {

    /** Du plus urgent au plus lointain ; à niveau égal, la date la plus proche d'abord. */
    static final Comparator<DueItem> BY_URGENCY = Comparator
            .comparing(DueItem::level, Comparator.reverseOrder())
            .thenComparing(DueItem::remainingDays, Comparator.nullsLast(Comparator.naturalOrder()))
            .thenComparing(DueItem::remainingKm, Comparator.nullsLast(Comparator.naturalOrder()))
            .thenComparing(DueItem::vehicleName);

    /** Origine d'une échéance. */
    enum Source {
        SCHEDULE,
        DOCUMENT
    }

    /** Vrai si l'échéance demande une action maintenant : proche ou dépassée, et pas reportée. */
    boolean isAlert() {
        return level != AlertLevel.OK && snoozedUntil == null;
    }

    /** Urgence retenue pour le statut du véhicule : un retard reporté reste « à prévoir ». */
    AlertLevel effectiveLevel() {
        return level == AlertLevel.OVERDUE && snoozedUntil != null ? AlertLevel.DUE_SOON : level;
    }
}
