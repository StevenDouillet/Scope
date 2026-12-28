package com.scope.garage.internal;

import java.util.List;
import java.util.UUID;

/** Accès aux dépenses saisies à la main. */
interface ExpenseRepository extends GarageRepository<Expense> {

    List<Expense> findByOwnerIdAndVehicleId(UUID ownerId, UUID vehicleId);
}
