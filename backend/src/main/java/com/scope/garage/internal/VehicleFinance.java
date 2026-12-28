package com.scope.garage.internal;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.persistence.Embeddable;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.PositiveOrZero;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.jspecify.annotations.Nullable;

/**
 * Achat, valeur et vente d'un véhicule. Le prix d'achat compte dans les dépenses, sans y
 * être recopié.
 *
 * @param purchaseMileageKm kilométrage à l'achat, base du coût au kilomètre
 * @param soldOn date de vente ; renseignée, le véhicule est vendu
 */
@Embeddable
@Schema(description = "Achat, valeur et vente")
record VehicleFinance(
        @Nullable LocalDate purchasedOn,
        @PositiveOrZero @Digits(integer = 10, fraction = 2) @Nullable BigDecimal purchasePrice,
        @PositiveOrZero @Max(VehicleSheet.MAX_MILEAGE_KM) @Nullable Integer purchaseMileageKm,
        @PositiveOrZero @Digits(integer = 10, fraction = 2) @Nullable BigDecimal estimatedValue,
        @Nullable LocalDate soldOn,
        @PositiveOrZero @Digits(integer = 10, fraction = 2) @Nullable BigDecimal salePrice) {

    static final VehicleFinance NONE = new VehicleFinance(null, null, null, null, null, null);
}
