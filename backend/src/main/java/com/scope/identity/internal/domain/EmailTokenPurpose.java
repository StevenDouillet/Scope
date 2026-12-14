package com.scope.identity.internal.domain;

/** Usage d'un lien envoyé par e-mail. */
public enum EmailTokenPurpose {
    /** Confirmation de l'adresse après une inscription. */
    VERIFY_EMAIL,
    /** Choix d'un nouveau mot de passe. */
    RESET_PASSWORD
}
