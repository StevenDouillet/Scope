package com.scope.garage.internal;

/** Avancement d'une amélioration, dans l'ordre des colonnes du kanban. */
enum UpgradeStatus {
    IDEA,
    TO_BUY,
    ORDERED,
    IN_PROGRESS,
    ON_HOLD,
    DONE,
    ABANDONED;

    /** Vrai tant que l'amélioration compte dans le budget prévisionnel. */
    boolean isOpen() {
        return this != DONE && this != ABANDONED;
    }
}
