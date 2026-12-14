package com.scope.identity.internal.application;

/** L'e-mail n'a pas pu être envoyé (HTTP 503) ; l'opération est annulée. */
public class MailDeliveryException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public MailDeliveryException(Throwable cause) {
        super("Envoi de l'e-mail impossible", cause);
    }
}
