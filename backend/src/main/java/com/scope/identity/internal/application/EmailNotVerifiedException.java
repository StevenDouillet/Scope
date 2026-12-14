package com.scope.identity.internal.application;

/** Mot de passe correct, mais adresse pas encore confirmée (HTTP 403). */
public class EmailNotVerifiedException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public EmailNotVerifiedException() {
        super("Adresse non confirmée");
    }
}
