package com.scope.identity.internal.application;

/** Les comptes par e-mail et mot de passe sont désactivés : seule la connexion Google est ouverte. */
public class PasswordAccountsDisabledException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public PasswordAccountsDisabledException() {
        super("Comptes par e-mail désactivés");
    }
}
