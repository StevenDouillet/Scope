package com.scope.calendar.internal;

/** Raison pour laquelle un calendrier n'a pas pu être lu, avec le message destiné à l'utilisateur. */
enum FeedFailure {
    INVALID_LINK("Ce lien n'est pas accepté. Colle l'adresse https:// ou webcal:// du calendrier."),
    REFUSED("Ce lien ne donne pas ou plus accès au calendrier. Copie-le à nouveau depuis Google ou iCloud."),
    UNREACHABLE("Le calendrier ne répond pas. Réessaie dans quelques minutes."),
    NOT_A_CALENDAR("Ce lien ouvre une page, pas un calendrier. Prends l'adresse au format iCal."),
    TOO_LARGE("Ce calendrier est trop volumineux.");

    private final String message;

    FeedFailure(String message) {
        this.message = message;
    }

    String message() {
        return message;
    }
}
