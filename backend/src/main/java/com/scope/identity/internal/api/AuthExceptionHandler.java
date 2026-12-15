package com.scope.identity.internal.api;

import com.scope.identity.internal.application.AccountLockedException;
import com.scope.identity.internal.application.EmailNotVerifiedException;
import com.scope.identity.internal.application.InvalidCredentialsException;
import com.scope.identity.internal.application.InvalidEmailLinkException;
import com.scope.identity.internal.application.InvalidGoogleTokenException;
import com.scope.identity.internal.application.InvalidRefreshTokenException;
import com.scope.identity.internal.application.MailDeliveryException;
import com.scope.identity.internal.application.PasswordAccountsDisabledException;
import com.scope.identity.internal.application.UnknownUserException;
import com.scope.identity.internal.application.WeakPasswordException;
import java.net.URI;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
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
 * audience, jeton réutilisé, adresse inconnue…) n'est pas révélée au client.</p>
 *
 * <p>Les erreurs que l'interface traite à part portent un {@code type} stable
 * ({@code urn:scope:problem:…}) : l'interface affiche alors son propre texte, traduit.</p>
 */
@RestControllerAdvice
@Order(Ordered.HIGHEST_PRECEDENCE)
class AuthExceptionHandler {

    private static final Logger LOG = LoggerFactory.getLogger(AuthExceptionHandler.class);

    @ExceptionHandler(InvalidGoogleTokenException.class)
    ProblemDetail invalidGoogleToken() {
        return problem(HttpStatus.UNAUTHORIZED, "google-sign-in-failed", "Connexion impossible",
                "La connexion Google n'a pas pu être vérifiée.");
    }

    @ExceptionHandler({InvalidRefreshTokenException.class, UnknownUserException.class})
    ProblemDetail invalidSession() {
        return problem(HttpStatus.UNAUTHORIZED, "session-expired", "Session expirée", "Reconnecte-toi pour continuer.");
    }

    @ExceptionHandler(InvalidCredentialsException.class)
    ProblemDetail invalidCredentials() {
        return problem(HttpStatus.UNAUTHORIZED, "invalid-credentials", "Connexion impossible",
                "E-mail ou mot de passe incorrect.");
    }

    @ExceptionHandler(EmailNotVerifiedException.class)
    ProblemDetail emailNotVerified() {
        return problem(HttpStatus.FORBIDDEN, "email-not-verified", "Adresse non confirmée",
                "Confirme ton adresse avec le lien reçu par e-mail.");
    }

    @ExceptionHandler(AccountLockedException.class)
    ProblemDetail accountLocked() {
        return problem(HttpStatus.TOO_MANY_REQUESTS, "account-locked", "Trop de tentatives",
                "Trop de tentatives. Réessaie dans quelques minutes ou réinitialise ton mot de passe.");
    }

    @ExceptionHandler(InvalidEmailLinkException.class)
    ProblemDetail invalidEmailLink() {
        return problem(HttpStatus.BAD_REQUEST, "invalid-link", "Lien invalide",
                "Ce lien n'est plus valide. Demande-en un nouveau.");
    }

    @ExceptionHandler(WeakPasswordException.class)
    ProblemDetail weakPassword() {
        return problem(HttpStatus.BAD_REQUEST, "weak-password", "Mot de passe refusé",
                "Choisis un mot de passe d'au moins 10 caractères.");
    }

    @ExceptionHandler(PasswordAccountsDisabledException.class)
    ProblemDetail passwordAccountsDisabled() {
        return problem(HttpStatus.FORBIDDEN, "password-accounts-disabled", "Connexion par e-mail fermée",
                "La connexion par e-mail n'est pas ouverte. Connecte-toi avec Google.");
    }

    @ExceptionHandler(MailDeliveryException.class)
    ProblemDetail mailDelivery(MailDeliveryException ex) {
        // Pas de pile ni de message : ils peuvent contenir l'adresse du destinataire.
        LOG.error("Échec de l'envoi d'un e-mail de compte : {}", ex.getCause().getClass().getSimpleName());
        return problem(HttpStatus.SERVICE_UNAVAILABLE, "mail-unavailable", "Envoi impossible",
                "L'e-mail n'a pas pu être envoyé. Réessaie dans quelques minutes.");
    }

    private static ProblemDetail problem(HttpStatus status, String code, String title, String detail) {
        var problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setType(URI.create("urn:scope:problem:" + code));
        problem.setTitle(title);
        return problem;
    }
}
