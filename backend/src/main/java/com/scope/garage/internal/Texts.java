package com.scope.garage.internal;

import org.jspecify.annotations.Nullable;

/** Nettoyage des textes facultatifs. */
final class Texts {

    private Texts() {
    }

    /**
     * @param value texte saisi
     * @return texte sans espaces autour, {@code null} s'il est vide
     */
    static @Nullable String clean(@Nullable String value) {
        return value == null || value.isBlank() ? null : value.strip();
    }

    /**
     * @param value texte obligatoire, déjà validé par le contrôleur
     * @return texte sans espaces autour
     * @throws IllegalArgumentException s'il est vide
     */
    static String require(String value) {
        if (value.isBlank()) {
            throw new IllegalArgumentException("Texte obligatoire vide");
        }
        return value.strip();
    }
}
