package com.scope.shortcuts.internal;

import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** Traduit les erreurs du module en {@link ProblemDetail}. */
@RestControllerAdvice(assignableTypes = ShortcutController.class)
@Order(Ordered.HIGHEST_PRECEDENCE)
class ShortcutExceptionHandler {

    /** Raccourci absent ou appartenant à un autre utilisateur : même réponse 404. */
    @ExceptionHandler(ShortcutNotFoundException.class)
    ProblemDetail notFound() {
        var problem = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, "Ce raccourci n'existe pas ou plus.");
        problem.setTitle("Raccourci introuvable");
        return problem;
    }
}
