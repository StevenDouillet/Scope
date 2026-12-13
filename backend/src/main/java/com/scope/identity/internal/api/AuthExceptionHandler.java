package com.scope.identity.internal.api;

import com.scope.identity.internal.application.InvalidGoogleTokenException;
import com.scope.identity.internal.application.InvalidRefreshTokenException;
import com.scope.identity.internal.application.UnknownUserException;
import com.scope.identity.internal.application.UserNotAllowedException;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * Traduit les erreurs d'authentification en {@link ProblemDetail}.
 *
 * <p>Les messages restent volontairement génériques : la cause précise (signature,
 * audience, jeton réutilisé…) n'est pas révélée au client.</p>
 */
@RestControllerAdvice
@Order(Ordered.HIGHEST_PRECEDENCE)
class AuthExceptionHandler {

    @ExceptionHandler(InvalidGoogleTokenException.class)
    ProblemDetail invalidGoogleToken() {
        return problem(HttpStatus.UNAUTHORIZED, "Connexion impossible", "La connexion Google n'a pas pu être vérifiée.");
    }

    @ExceptionHandler({InvalidRefreshTokenException.class, UnknownUserException.class})
    ProblemDetail invalidSession() {
        return problem(HttpStatus.UNAUTHORIZED, "Session expirée", "Reconnecte-toi pour continuer.");
    }

    @ExceptionHandler(UserNotAllowedException.class)
    ProblemDetail notAllowed() {
        return problem(HttpStatus.FORBIDDEN, "Compte non autorisé", "Ce compte Google n'a pas accès à Scope.");
    }

    private static ProblemDetail problem(HttpStatus status, String title, String detail) {
        var problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setTitle(title);
        return problem;
    }
}
