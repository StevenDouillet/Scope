package com.scope.garage.internal;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.PositiveOrZero;
import org.jspecify.annotations.Nullable;

/** Caractéristiques techniques d'un véhicule, toutes facultatives. */
@Embeddable
@Schema(description = "Caractéristiques techniques, toutes facultatives")
record VehicleSpecs(
        @PositiveOrZero @Max(MAX) @Nullable Integer powerHp,
        @Enumerated(EnumType.STRING) @Nullable Fuel fuel,
        @Enumerated(EnumType.STRING) @Nullable Gearbox gearbox,
        @Enumerated(EnumType.STRING) @Nullable Drivetrain drivetrain) {

    static final int MAX = 100_000;
    static final VehicleSpecs NONE = new VehicleSpecs(null, null, null, null);
}
