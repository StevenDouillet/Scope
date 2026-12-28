package com.scope.garage.internal;

import java.util.List;
import java.util.UUID;

/** Accès aux améliorations. */
interface UpgradeRepository extends GarageRepository<Upgrade> {

    List<Upgrade> findByOwnerIdAndVehicleId(UUID ownerId, UUID vehicleId);
}
