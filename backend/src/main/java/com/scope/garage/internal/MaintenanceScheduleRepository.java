package com.scope.garage.internal;

import java.util.List;
import java.util.UUID;

/** Accès aux échéances. */
interface MaintenanceScheduleRepository extends GarageRepository<MaintenanceSchedule> {

    List<MaintenanceSchedule> findByOwnerIdAndVehicleId(UUID ownerId, UUID vehicleId);
}
