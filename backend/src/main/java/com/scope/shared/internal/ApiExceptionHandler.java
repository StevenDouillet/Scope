package com.scope.shared.internal;

import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/**
 * Traduit les exceptions en réponses {@link ProblemDetail} (RFC 9457).
 *
 * <p>Les exceptions standard de Spring MVC (corps illisible, méthode non supportée,
 * ressource introuvable…) sont déjà traduites par {@link ResponseEntityExceptionHandler}.
 * Cette classe ajoute :</p>
 * <ul>
 *   <li>le détail des champs invalides pour les erreurs de validation, dans la
 *       propriété {@code errors} ;</li>
 *   <li>une réponse 500 générique pour toute exception inattendue, <strong>sans</strong>
 *       message ni trace technique : l'erreur est journalisée côté serveur uniquement.</li>
 * </ul>
 */
@RestControllerAdvice
class ApiExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger LOG = LoggerFactory.getLogger(ApiExceptionHandler.class);

    /**
     * Erreur de validation d'un corps de requête ({@code @Valid}).
     *
     * <p>Chaque champ invalide est listé avec son message, pour que le client
     * puisse l'afficher à côté du champ concerné.</p>
     */
    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(
            MethodArgumentNotValidException ex,
            HttpHeaders headers,
            HttpStatusCode status,
            WebRequest request) {
        var problem = ProblemDetail.forStatusAndDetail(status, "La requête contient des données invalides.");
        problem.setTitle("Données invalides");
        List<Map<String, String>> errors = ex.getBindingResult().getFieldErrors().stream()
                .map(error -> Map.of(
                        "field", error.getField(),
                        "message", String.valueOf(error.getDefaultMessage())))
                .toList();
        problem.setProperty("errors", errors);
        return handleExceptionInternal(ex, problem, headers, status, request);
    }

    /**
     * Toute exception non prévue : réponse 500 neutre, détail journalisé.
     *
     * @param ex exception levée par un contrôleur ou un service
     * @return problème générique, sans information technique
     */
    @ExceptionHandler(Exception.class)
    ProblemDetail handleUnexpected(Exception ex) {
        LOG.error("Erreur inattendue lors du traitement de la requête", ex);
        var problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.INTERNAL_SERVER_ERROR, "Une erreur inattendue est survenue.");
        problem.setTitle("Erreur interne");
        return problem;
    }
}
