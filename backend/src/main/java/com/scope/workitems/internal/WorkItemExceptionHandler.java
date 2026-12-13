package com.scope.workitems.internal;

import com.scope.workitems.WorkItemNotFoundException;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** Traduit les erreurs communes aux éléments de travail en {@link ProblemDetail}. */
@RestControllerAdvice
@Order(Ordered.HIGHEST_PRECEDENCE)
class WorkItemExceptionHandler {

    /** Élément absent ou appartenant à un autre utilisateur : même réponse 404. */
    @ExceptionHandler(WorkItemNotFoundException.class)
    ProblemDetail notFound() {
        var problem = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, "Cet élément n'existe pas ou plus.");
        problem.setTitle("Élément introuvable");
        return problem;
    }
}
