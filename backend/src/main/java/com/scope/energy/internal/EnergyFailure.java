package com.scope.energy.internal;

/** Raison pour laquelle la consommation n'a pas pu être lue, avec le message destiné à l'utilisateur. */
enum EnergyFailure {
    INVALID_TOKEN("Ce jeton n'est pas valide ou a expiré. Refais l'autorisation sur conso.boris.sh."),
    NO_CONSENT("Enedis n'autorise plus la lecture. Refais l'autorisation sur conso.boris.sh."),
    NOT_HOLDER("Enedis ne reconnaît pas le titulaire du compteur. C'est la personne au nom du contrat qui doit "
            + "donner l'autorisation, depuis son compte. Juste après un emménagement, patiente quelques jours."),
    BLOCKED("Conso API bloque les demandes de Scope. Inutile d'insister : une seule lecture sera tentée par jour."),
    NO_DATA("Enedis n'a pas encore de données pour ce compteur. Elles arrivent en général sous un à deux jours."),
    UNREACHABLE("Enedis ne répond pas. Nouvel essai automatique dans quelques heures.");

    private final String message;

    EnergyFailure(String message) {
        this.message = message;
    }

    String message() {
        return message;
    }

    /** Vrai si un nouvel essai le même jour peut réussir sans action de l'utilisateur. */
    boolean isTemporary() {
        return this == NO_DATA || this == UNREACHABLE;
    }
}
