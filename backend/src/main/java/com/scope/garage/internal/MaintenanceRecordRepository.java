package com.scope.garage.internal;

import java.util.List;
import java.util.UUID;

/** Accès aux entretiens réalisés. */
interface MaintenanceRecordRepository extends GarageRepository<MaintenanceRecord> {

    List<MaintenanceRecord> findByOwnerIdAndVehicleId(UUID ownerId, UUID vehicleId);

    List<MaintenanceRecord> findByOwnerIdAndScheduleId(UUID ownerId, UUID scheduleId);
}
