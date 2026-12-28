package com.scope.garage.internal;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.jspecify.annotations.Nullable;

/** Dépense saisie à la main. */
@Schema(description = "Dépense saisie à la main")
record ExpenseDraft(
        @NotNull ExpenseCategory category,
        @NotBlank @Size(max = 200) String title,
        @NotNull @PositiveOrZero @Digits(integer = 10, fraction = 2) BigDecimal amount,
        @NotNull LocalDate spentOn,
        @Size(max = 200) @Nullable String supplier,
        @Size(max = 10_000) @Nullable String notes) {
}
