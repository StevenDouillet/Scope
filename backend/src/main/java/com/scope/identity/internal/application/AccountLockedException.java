package com.scope.identity.internal.application;

/** Connexion par mot de passe bloquée après trop d'échecs (HTTP 429). */
public class AccountLockedException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public AccountLockedException() {
        super("Compte temporairement bloqué");
    }
}
