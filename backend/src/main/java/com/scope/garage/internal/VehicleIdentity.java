package com.scope.garage.internal;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.persistence.Embeddable;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.jspecify.annotations.Nullable;

/**
 * Identité d'un véhicule. Seules la marque et le modèle sont obligatoires.
 *
 * @param name surnom, à défaut « Marque Modèle »
 * @param trimLevel version et finition
 */
@Embeddable
@Schema(description = "Identité du véhicule ; marque et modèle obligatoires")
record VehicleIdentity(
        @Size(max = 100) @Nullable String name,
        @NotBlank @Size(max = 100) String make,
        @NotBlank @Size(max = 100) String model,
        @Size(max = 100) @Nullable String trimLevel,
        @Min(1880) @Max(2100) @Nullable Integer modelYear,
        @Size(max = 100) @Nullable String color,
        @Size(max = 20) @Nullable String licensePlate,
        @Size(max = 30) @Nullable String vin) {

    /** Textes sans espaces superflus, à enregistrer. */
    VehicleIdentity cleaned() {
        return new VehicleIdentity(Texts.clean(name), Texts.require(make), Texts.require(model),
                Texts.clean(trimLevel), modelYear, Texts.clean(color), Texts.clean(licensePlate), Texts.clean(vin));
    }

    /** Nom affiché partout. */
    String displayName() {
        return name != null ? name : make + " " + model;
    }
}
