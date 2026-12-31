package com.scope.energy.internal;

/** Consommation illisible, pour une raison expliquée à l'utilisateur. */
class EnergyException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final EnergyFailure failure;

    EnergyException(EnergyFailure failure) {
        super(failure.name());
        this.failure = failure;
    }

    EnergyFailure failure() {
        return failure;
    }
}
