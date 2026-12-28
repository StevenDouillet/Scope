package com.scope.garage.internal;

import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.util.List;
import org.jspecify.annotations.Nullable;

/**
 * Dépenses filtrées d'un véhicule et leurs statistiques. Le prix d'achat, qui écraserait
 * le reste, n'est compté que dans {@code purchase}.
 *
 * @param entries dépenses, des plus récentes aux plus anciennes
 * @param total somme des dépenses, hors achat
 * @param purchase prix d'achat, zéro s'il n'est pas dans la sélection
 * @param byCategory total par catégorie, du plus élevé au plus faible
 * @param costPerKm dépenses par kilomètre depuis l'achat, toutes périodes confondues ;
 *                  absent si la distance parcourue est inconnue
 * @param byMonth douze mois au plus, sans trou, jusqu'à la fin de la période
 * @param byYear années présentes, dans l'ordre
 */
@Schema(description = "Dépenses et statistiques")
record ExpenseReport(
        List<LedgerEntry> entries,
        BigDecimal total,
        BigDecimal purchase,
        List<CategoryTotal> byCategory,
        @Nullable BigDecimal costPerKm,
        List<PeriodTotal> byMonth,
        List<PeriodTotal> byYear) {

    /** Total d'une catégorie. */
    record CategoryTotal(ExpenseCategory category, BigDecimal total) {
    }

    /** Total d'un mois ({@code 2026-12}) ou d'une année ({@code 2026}), hors achat. */
    record PeriodTotal(String period, BigDecimal total) {
    }
}
