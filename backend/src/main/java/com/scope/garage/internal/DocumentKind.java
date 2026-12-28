package com.scope.garage.internal;

import java.util.Optional;
import org.jspecify.annotations.Nullable;

/** Nature d'un document. */
enum DocumentKind {
    REGISTRATION(VehicleFeature.REGISTRATION),
    INSURANCE(VehicleFeature.INSURANCE),
    INSPECTION(VehicleFeature.INSPECTION),
    PURCHASE_INVOICE(null),
    MAINTENANCE_INVOICE(null),
    MANUAL(null),
    CERTIFICATE(null),
    ALIGNMENT_REPORT(null),
    DYNO_REPORT(null),
    OTHER(null);

    private final @Nullable VehicleFeature feature;

    DocumentKind(@Nullable VehicleFeature feature) {
        this.feature = feature;
    }

    /**
     * Suivi administratif du véhicule auquel ce document appartient. Seul le plus récent des
     * documents d'un tel suivi peut alerter : une assurance renouvelée remplace l'ancienne.
     */
    Optional<VehicleFeature> feature() {
        return Optional.ofNullable(feature);
    }
}
