package com.scope.calendar.internal;

import java.io.Serial;

/** Calendrier illisible. Ne porte jamais l'adresse, qui est un secret. */
class FeedException extends RuntimeException {

    @Serial
    private static final long serialVersionUID = 1L;

    private final FeedFailure failure;

    FeedException(FeedFailure failure) {
        super(failure.name());
        this.failure = failure;
    }

    FeedFailure failure() {
        return failure;
    }
}
