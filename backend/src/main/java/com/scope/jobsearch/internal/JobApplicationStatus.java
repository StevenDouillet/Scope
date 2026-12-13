package com.scope.jobsearch.internal;

/** Étape d'une candidature. */
enum JobApplicationStatus {
    WISHLIST, APPLIED, INTERVIEW, OFFER, REJECTED;

    /** Étapes où une relance peut être conseillée. */
    boolean awaitsAnswer() {
        return this == APPLIED || this == INTERVIEW;
    }
}
