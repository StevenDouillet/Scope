package com.scope.identity.internal.application;

/** Lien reçu par e-mail inconnu, expiré ou déjà utilisé (HTTP 400). */
public class InvalidEmailLinkException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public InvalidEmailLinkException() {
        super("Lien invalide");
    }
}
