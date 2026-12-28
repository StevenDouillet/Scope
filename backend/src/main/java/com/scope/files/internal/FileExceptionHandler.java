package com.scope.files.internal;

import java.net.URI;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** Traduit les erreurs du module en {@link ProblemDetail}. */
@RestControllerAdvice(assignableTypes = FileController.class)
@Order(Ordered.HIGHEST_PRECEDENCE)
class FileExceptionHandler {

    /** Fichier absent ou appartenant à un autre utilisateur : même réponse 404. */
    @ExceptionHandler(FileNotFoundException.class)
    ProblemDetail notFound() {
        return problem(HttpStatus.NOT_FOUND, "file-not-found", "Fichier introuvable",
                "Ce fichier n'existe pas ou plus.");
    }

    @ExceptionHandler(FileRejectedException.class)
    ProblemDetail rejected(FileRejectedException ex) {
        return switch (ex.getReason()) {
            case UNSUPPORTED_TYPE -> problem(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "unsupported-file", "Format refusé",
                    "Seuls les PDF et les images PNG, JPEG ou WebP sont acceptés.");
            case QUOTA_EXCEEDED -> problem(HttpStatus.CONTENT_TOO_LARGE, "file-quota-exceeded", "Espace plein",
                    "Ton espace de stockage est plein. Supprime des photos ou des documents.");
        };
    }

    private static ProblemDetail problem(HttpStatus status, String code, String title, String detail) {
        var problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setType(URI.create("urn:scope:problem:" + code));
        problem.setTitle(title);
        return problem;
    }
}
