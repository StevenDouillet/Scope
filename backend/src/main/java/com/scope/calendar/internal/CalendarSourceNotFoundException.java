package com.scope.calendar.internal;

import java.io.Serial;
import java.util.UUID;

/** Calendrier absent ou appartenant à un autre utilisateur. */
class CalendarSourceNotFoundException extends RuntimeException {

    @Serial
    private static final long serialVersionUID = 1L;

    CalendarSourceNotFoundException(UUID id) {
        super("Calendrier introuvable : " + id);
    }
}
