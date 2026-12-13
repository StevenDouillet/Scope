package com.scope.identity.internal.application;

/** L'ID token Google présenté à la connexion n'est pas valide (HTTP 401). */
public class InvalidGoogleTokenException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public InvalidGoogleTokenException(String message, Throwable cause) {
        super(message, cause);
    }
}
