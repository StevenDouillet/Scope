package com.scope.files.internal;

import java.util.UUID;

/** Fichier absent, ou appartenant à un autre utilisateur (même réponse dans les deux cas). */
class FileNotFoundException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    FileNotFoundException(UUID id) {
        super("Fichier introuvable : " + id);
    }
}
