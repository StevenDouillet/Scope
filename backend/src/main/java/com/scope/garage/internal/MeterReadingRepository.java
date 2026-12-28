package com.scope.garage.internal;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Accès aux relevés de kilométrage. */
interface MeterReadingRepository extends GarageRepository<MeterReading> {

    List<MeterReading> findByOwnerIdAndVehicleId(UUID ownerId, UUID vehicleId);

    Optional<MeterReading> findByVehicleIdAndReadOn(UUID vehicleId, LocalDate readOn);
}
