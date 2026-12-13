package com.scope.identity.internal.application;

/** Le compte Google est valide mais son adresse n'est pas dans la liste blanche (HTTP 403). */
public class UserNotAllowedException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public UserNotAllowedException() {
        super("Compte non autorisé");
    }
}
