package com.scope.garage.internal;

import java.util.UUID;

/** Élément du garage absent, ou appartenant à un autre utilisateur (même réponse dans les deux cas). */
class GarageItemNotFoundException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    GarageItemNotFoundException(UUID id) {
        super("Élément du garage introuvable : " + id);
    }
}
