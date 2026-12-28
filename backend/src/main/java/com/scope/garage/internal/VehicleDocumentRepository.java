package com.scope.garage.internal;

import java.util.List;
import java.util.UUID;

/** Accès aux documents. */
interface VehicleDocumentRepository extends GarageRepository<VehicleDocument> {

    List<VehicleDocument> findByOwnerIdAndVehicleId(UUID ownerId, UUID vehicleId);
}
