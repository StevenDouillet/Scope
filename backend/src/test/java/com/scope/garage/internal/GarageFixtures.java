package com.scope.garage.internal;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/** Saisies minimales pour les tests du garage. */
final class GarageFixtures {

    static final Instant NOW = Instant.parse("2026-12-14T10:00:00Z");
    static final LocalDate TODAY = LocalDate.parse("2026-12-14");

    private GarageFixtures() {
    }

    static VehicleSheet sheet(String make, String model, VehicleUsage usage, @Nullable Integer mileageKm,
            @Nullable VehicleFinance finance) {
        return new VehicleSheet(new VehicleIdentity(null, make, model, null, null, null, null, null), null, finance,
                usage, null, null, mileageKm, null);
    }

    static VehicleSheet sheet(VehicleUsage usage, @Nullable Integer mileageKm) {
        return sheet("BMW", "M2", usage, mileageKm, null);
    }

    static Vehicle vehicle(VehicleUsage usage, @Nullable Integer mileageKm) {
        var vehicle = new Vehicle(UUID.randomUUID(), sheet(usage, mileageKm), NOW);
        vehicle.raiseMileage(mileageKm, NOW);
        return vehicle;
    }

    /** Règle récurrente. */
    static ScheduleDraft every(MaintenanceType type, @Nullable Integer months, @Nullable Integer intervalKm,
            @Nullable String lastOn, @Nullable Integer lastKm) {
        return new ScheduleDraft(type, null, null, months, intervalKm,
                lastOn == null ? null : LocalDate.parse(lastOn), lastKm, null, null, null, null);
    }

    /** Échéance unique. */
    static ScheduleDraft once(MaintenanceType type, @Nullable String dueOn, @Nullable Integer dueKm) {
        return new ScheduleDraft(type, null, null, null, null, null, null,
                dueOn == null ? null : LocalDate.parse(dueOn), dueKm, null, null);
    }

    static MaintenanceDraft done(MaintenanceType type, String on, @Nullable Integer mileageKm, @Nullable String cost) {
        return new MaintenanceDraft(type, null, null, LocalDate.parse(on), mileageKm, false, null, null, null, null,
                cost == null ? null : new BigDecimal(cost), null, null);
    }

    static UpgradeDraft upgrade(String title, UpgradeStatus status, @Nullable String estimated,
            @Nullable String actual) {
        return new UpgradeDraft(title, null, null, null, status,
                estimated == null ? null : new BigDecimal(estimated),
                actual == null ? null : new BigDecimal(actual), null, null, null, null, null, null);
    }

    static DocumentDraft document(DocumentKind kind, @Nullable String expiresOn, @Nullable Integer reminderDays) {
        return new DocumentDraft(kind, null, null, null, expiresOn == null ? null : LocalDate.parse(expiresOn),
                reminderDays, null);
    }

    static ExpenseDraft expense(ExpenseCategory category, String title, String amount, String on) {
        return new ExpenseDraft(category, title, new BigDecimal(amount), LocalDate.parse(on), null, null);
    }
}
