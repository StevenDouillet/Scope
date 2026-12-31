package com.scope.energy.internal;

import java.net.URI;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** Traduit les erreurs du module en {@link ProblemDetail}. */
@RestControllerAdvice(assignableTypes = EnergyController.class)
@Order(Ordered.HIGHEST_PRECEDENCE)
class EnergyExceptionHandler {

    @ExceptionHandler(MeterNotFoundException.class)
    ProblemDetail notFound() {
        return problem(HttpStatus.NOT_FOUND, "energy-meter-not-found", "Aucun compteur", "Relie d'abord ton compteur.");
    }

    /** Jeton refusé, avec la marche à suivre. */
    @ExceptionHandler(EnergyException.class)
    ProblemDetail unreadable(EnergyException e) {
        return problem(HttpStatus.UNPROCESSABLE_CONTENT, "energy-unreadable", "Compteur illisible",
                e.failure().message());
    }

    /** Prix creux sans plage horaire, ou l'inverse. */
    @ExceptionHandler(IllegalArgumentException.class)
    ProblemDetail invalid() {
        return problem(HttpStatus.BAD_REQUEST, "energy-invalid-tariff", "Tarif incomplet",
                "En heures creuses, il faut un prix et au moins une plage horaire.");
    }

    private static ProblemDetail problem(HttpStatus status, String code, String title, String detail) {
        var problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setType(URI.create("urn:scope:problem:" + code));
        problem.setTitle(title);
        return problem;
    }
}
