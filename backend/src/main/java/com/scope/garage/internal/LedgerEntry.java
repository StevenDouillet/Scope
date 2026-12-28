package com.scope.garage.internal;

import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/**
 * Ligne de dépense, saisie à la main ou lue depuis son opération d'origine.
 *
 * @param origin opération d'où vient le montant
 * @param id identifiant de cette opération (dépense, entretien, amélioration ou véhicule)
 * @param kind type d'entretien, pour afficher un libellé sans intitulé
 * @param title intitulé, absent pour un achat ou un entretien sans intitulé
 * @param spentOn date ; absente pour un achat non daté
 */
@Schema(description = "Dépense d'un véhicule, liée à son opération d'origine")
record LedgerEntry(
        Origin origin,
        UUID id,
        UUID vehicleId,
        ExpenseCategory category,
        @Nullable MaintenanceType kind,
        @Nullable String title,
        @Nullable String supplier,
        @Nullable String notes,
        @Nullable LocalDate spentOn,
        BigDecimal amount) {

    /** Origine d'une dépense. */
    enum Origin {
        MANUAL,
        MAINTENANCE,
        UPGRADE,
        PURCHASE
    }

    /** Prix d'achat du véhicule, compté à part des autres dépenses. */
    boolean isPurchase() {
        return origin == Origin.PURCHASE;
    }
}
