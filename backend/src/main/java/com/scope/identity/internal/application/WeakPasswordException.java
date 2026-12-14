package com.scope.identity.internal.application;

/** Mot de passe refusé par la politique de Scope (HTTP 400). */
public class WeakPasswordException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public WeakPasswordException() {
        super("Mot de passe refusé");
    }
}
