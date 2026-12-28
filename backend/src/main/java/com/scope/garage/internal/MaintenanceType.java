package com.scope.garage.internal;

/** Type d'entretien ou d'échéance ; un intitulé libre peut toujours le préciser. */
enum MaintenanceType {
    ENGINE_OIL(true),
    TRANSMISSION_OIL(true),
    FILTERS(true),
    SPARK_PLUGS(true),
    TIMING(false),
    BRAKE_FLUID(true),
    COOLANT(true),
    BRAKES(true),
    TYRES(true),
    ALIGNMENT(false),
    SUSPENSION(false),
    BATTERY(false),
    SERVICE(false),
    REPAIR(false),
    /** Contrôle technique : ignoré quand ce suivi est désactivé sur le véhicule. */
    INSPECTION(false),
    /** Simple rappel : il se termine sans créer d'entretien. */
    REMINDER(false),
    OTHER(false);

    private final boolean consumable;

    MaintenanceType(boolean consumable) {
        this.consumable = consumable;
    }

    /** Vrai pour une pièce d'usure ou un fluide, suivi dans les consommables. */
    boolean isConsumable() {
        return consumable;
    }

    /** Catégorie de dépense d'un entretien de ce type. */
    ExpenseCategory expenseCategory() {
        return switch (this) {
            case REPAIR -> ExpenseCategory.REPAIR;
            case INSPECTION -> ExpenseCategory.INSPECTION;
            default -> ExpenseCategory.MAINTENANCE;
        };
    }
}
