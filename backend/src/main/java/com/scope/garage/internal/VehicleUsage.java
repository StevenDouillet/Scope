package com.scope.garage.internal;

import java.util.EnumSet;
import java.util.Set;

/** Usage d'un véhicule. Il propose des suivis de départ, modifiables ensuite un par un. */
enum VehicleUsage {
    ROAD(EnumSet.of(VehicleFeature.MILEAGE, VehicleFeature.REGISTRATION, VehicleFeature.INSURANCE,
            VehicleFeature.INSPECTION, VehicleFeature.CONSUMABLES)),
    /** Ni kilométrage, ni assurance, ni contrôle technique : aucune alerte administrative. */
    TRACK(EnumSet.of(VehicleFeature.CONSUMABLES)),
    MIXED(EnumSet.allOf(VehicleFeature.class)),
    COLLECTION(EnumSet.of(VehicleFeature.MILEAGE, VehicleFeature.REGISTRATION, VehicleFeature.INSURANCE,
            VehicleFeature.INSPECTION, VehicleFeature.CONSUMABLES)),
    /** Projet ou restauration : véhicule en général immobilisé. */
    PROJECT(EnumSet.of(VehicleFeature.MILEAGE, VehicleFeature.REGISTRATION));

    private final Set<VehicleFeature> defaultFeatures;

    VehicleUsage(Set<VehicleFeature> defaultFeatures) {
        this.defaultFeatures = Set.copyOf(defaultFeatures);
    }

    Set<VehicleFeature> defaultFeatures() {
        return defaultFeatures;
    }
}
