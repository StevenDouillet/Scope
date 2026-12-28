package com.scope.garage.internal;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.util.UUID;

/** Relevé de kilométrage d'un véhicule, un par jour : un second relevé corrige le premier. */
@Entity
@Table(name = "garage_meter_readings")
class MeterReading {

    @Id
    private UUID id;

    @Column(name = "owner_id", nullable = false, updatable = false)
    private UUID ownerId;

    @Column(name = "vehicle_id", nullable = false, updatable = false)
    private UUID vehicleId;

    @Column(name = "read_on", nullable = false, updatable = false)
    private LocalDate readOn;

    @Column(name = "mileage_km", nullable = false)
    private int mileageKm;

    /** Réservé à JPA. */
    protected MeterReading() {
    }

    MeterReading(Vehicle vehicle, LocalDate readOn, int mileageKm) {
        this.id = UUID.randomUUID();
        this.ownerId = vehicle.getOwnerId();
        this.vehicleId = vehicle.getId();
        this.readOn = readOn;
        this.mileageKm = mileageKm;
    }

    void correct(int readKm) {
        this.mileageKm = readKm;
    }

    UUID getId() {
        return id;
    }

    LocalDate getReadOn() {
        return readOn;
    }

    int getMileageKm() {
        return mileageKm;
    }
}
