package com.scope.shortcuts.internal;

import java.util.UUID;

/** Raccourci absent, ou appartenant à un autre utilisateur (même réponse dans les deux cas). */
class ShortcutNotFoundException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    ShortcutNotFoundException(UUID id) {
        super("Raccourci introuvable : " + id);
    }
}
