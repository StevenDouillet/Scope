package com.scope.identity.internal.application;

/** E-mail ou mot de passe incorrect (HTTP 401). Ne précise jamais lequel des deux. */
public class InvalidCredentialsException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public InvalidCredentialsException() {
        super("Identifiants invalides");
    }
}
