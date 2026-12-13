package com.scope.identity.internal.application;

/** Le refresh token est inconnu, expiré ou déjà utilisé (HTTP 401). */
public class InvalidRefreshTokenException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public InvalidRefreshTokenException(String message) {
        super(message);
    }
}
