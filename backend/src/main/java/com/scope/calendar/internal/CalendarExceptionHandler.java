package com.scope.calendar.internal;

import java.net.URI;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** Traduit les erreurs du module en {@link ProblemDetail}. */
@RestControllerAdvice(assignableTypes = CalendarController.class)
@Order(Ordered.HIGHEST_PRECEDENCE)
class CalendarExceptionHandler {

    /** Calendrier absent ou appartenant à un autre utilisateur : même réponse 404. */
    @ExceptionHandler(CalendarSourceNotFoundException.class)
    ProblemDetail notFound() {
        return problem(HttpStatus.NOT_FOUND, "calendar-not-found", "Calendrier introuvable",
                "Ce calendrier n'existe pas ou plus.");
    }

    /** Lien refusé à l'ajout, avec la marche à suivre. */
    @ExceptionHandler(FeedException.class)
    ProblemDetail unreadable(FeedException e) {
        return problem(HttpStatus.UNPROCESSABLE_CONTENT, "calendar-unreadable", "Calendrier illisible",
                e.failure().message());
    }

    /** Limite du module dépassée : nombre de calendriers ou longueur de la période. */
    @ExceptionHandler(IllegalArgumentException.class)
    ProblemDetail invalid() {
        return problem(HttpStatus.BAD_REQUEST, "calendar-invalid-request", "Demande refusée",
                "Trop de calendriers suivis ou période trop longue.");
    }

    private static ProblemDetail problem(HttpStatus status, String code, String title, String detail) {
        var problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setType(URI.create("urn:scope:problem:" + code));
        problem.setTitle(title);
        return problem;
    }
}
