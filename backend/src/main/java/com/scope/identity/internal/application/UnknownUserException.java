package com.scope.identity.internal.application;

/** Le jeton désigne un utilisateur qui n'existe plus (HTTP 401). */
public class UnknownUserException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public UnknownUserException() {
        super("Utilisateur introuvable");
    }
}
