package com.scope.garage.internal;

import com.scope.files.StoredFile;
import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/** Vues JSON d'un véhicule. */
final class VehicleViews {

    private VehicleViews() {
    }

    /**
     * Carte d'un véhicule dans le garage.
     *
     * @param name nom affiché : surnom ou « Marque Modèle »
     * @param photoId photo du véhicule
     * @param status statut général, déduit des échéances
     * @param nextDue échéance la plus urgente
     * @param spentThisYear dépenses de l'année en cours, hors achat
     */
    @Schema(description = "Véhicule, vue de la page Mon Garage")
    record VehicleCard(
            UUID id,
            String name,
            String make,
            String model,
            @Nullable Integer modelYear,
            @Nullable String licensePlate,
            @Nullable Integer powerHp,
            VehicleUsage usage,
            VehicleCondition condition,
            Set<VehicleFeature> features,
            @Nullable Integer mileageKm,
            @Nullable UUID photoId,
            VehicleStatus status,
            @Nullable DueItem nextDue,
            BigDecimal spentThisYear,
            boolean archived) {
    }

    /**
     * Fiche complète d'un véhicule.
     *
     * @param card informations de la carte
     * @param photo photo du véhicule
     * @param dueItems échéances surveillées, de la plus urgente à la plus lointaine
     * @param consumables pièces d'usure et fluides déjà remplacés ; vide si ce suivi est désactivé
     * @param paperwork suivis administratifs activés
     */
    @Schema(description = "Fiche complète d'un véhicule")
    record VehicleDetails(
            VehicleCard card,
            VehicleIdentity identity,
            VehicleSpecs specs,
            VehicleFinance finance,
            @Nullable String notes,
            @Nullable StoredFile photo,
            List<DueItem> dueItems,
            List<Consumable> consumables,
            List<Paperwork> paperwork) {
    }

    /**
     * Dernier remplacement d'un consommable.
     *
     * @param sinceKm kilomètres parcourus depuis, absents si l'un des deux relevés manque
     */
    record Consumable(MaintenanceType type, LocalDate lastOn, @Nullable Integer sinceKm) {
    }

    /**
     * Situation d'un suivi administratif.
     *
     * @param expiresOn fin de validité, absente si elle n'est pas renseignée
     * @param level urgence, absente si aucune date n'est connue
     * @param documentId document en vigueur
     */
    record Paperwork(VehicleFeature feature, @Nullable LocalDate expiresOn, @Nullable AlertLevel level,
            @Nullable UUID documentId) {
    }

    /**
     * Suivis proposés pour un usage.
     */
    record UsageProfile(VehicleUsage usage, Set<VehicleFeature> features) {
    }

    /**
     * Nouvel élément enregistré.
     */
    record Created(UUID id) {
    }
}
