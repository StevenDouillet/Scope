package com.scope.garage.internal;

import java.net.URI;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** Traduit les erreurs du module en {@link ProblemDetail}. */
@RestControllerAdvice(basePackageClasses = GarageController.class)
@Order(Ordered.HIGHEST_PRECEDENCE)
class GarageExceptionHandler {

    /** Élément absent ou appartenant à un autre utilisateur : même réponse 404. */
    @ExceptionHandler(GarageItemNotFoundException.class)
    ProblemDetail notFound() {
        return problem(HttpStatus.NOT_FOUND, "garage-item-not-found", "Élément introuvable",
                "Cet élément du garage n'existe pas ou plus.");
    }

    /** Règle métier non respectée par une saisie pourtant bien formée. */
    @ExceptionHandler(IllegalArgumentException.class)
    ProblemDetail invalid() {
        return problem(HttpStatus.BAD_REQUEST, "garage-invalid-item", "Saisie incomplète",
                "Cette saisie est incomplète ou incohérente.");
    }

    private static ProblemDetail problem(HttpStatus status, String code, String title, String detail) {
        var problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setType(URI.create("urn:scope:problem:" + code));
        problem.setTitle(title);
        return problem;
    }
}
