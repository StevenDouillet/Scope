package com.scope.identity.internal.api;

import com.scope.identity.internal.api.AuthDtos.EmailRequest;
import com.scope.identity.internal.api.AuthDtos.EmailTokenRequest;
import com.scope.identity.internal.api.AuthDtos.PasswordLoginRequest;
import com.scope.identity.internal.api.AuthDtos.RegisterRequest;
import com.scope.identity.internal.api.AuthDtos.ResetPasswordRequest;
import com.scope.identity.internal.api.AuthDtos.TokenResponse;
import com.scope.identity.internal.application.AccountService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Comptes par e-mail et mot de passe (ADR 0010). Routes publiques.
 *
 * <p>Les opérations qui envoient un e-mail répondent toujours 202, que l'adresse ait
 * un compte ou non, pour ne pas révéler quelles adresses sont inscrites.</p>
 */
@RestController
@RequestMapping("/api/v1/auth")
@Tag(name = "Comptes", description = "Inscription, connexion par mot de passe et mot de passe oublié (ADR 0010)")
class AccountController {

    private final AccountService accountService;

    AccountController(AccountService accountService) {
        this.accountService = accountService;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.ACCEPTED)
    @Operation(summary = "Créer un compte",
            description = "Crée le compte et envoie un lien de confirmation. Si l'adresse a déjà un compte, "
                    + "son propriétaire est prévenu par e-mail. Toujours 202 ; 400 si le mot de passe est refusé.")
    void register(@Valid @RequestBody RegisterRequest request) {
        accountService.register(request.email(), request.password(), request.language());
    }

    @PostMapping("/verify-email")
    @Operation(summary = "Confirmer l'adresse",
            description = "Confirme l'adresse avec le jeton du lien reçu et délivre les jetons. "
                    + "400 si le lien est inconnu, expiré ou déjà utilisé.")
    TokenResponse verifyEmail(@Valid @RequestBody EmailTokenRequest request) {
        return TokenResponse.from(accountService.confirmEmail(request.token()));
    }

    @PostMapping("/resend-verification")
    @ResponseStatus(HttpStatus.ACCEPTED)
    @Operation(summary = "Renvoyer le lien de confirmation",
            description = "Renvoie un lien si l'adresse a un compte non confirmé (un envoi par minute au plus). "
                    + "Toujours 202.")
    void resendVerification(@Valid @RequestBody EmailRequest request) {
        accountService.resendVerification(request.email());
    }

    @PostMapping("/login")
    @Operation(summary = "Se connecter avec un e-mail et un mot de passe",
            description = "401 si l'adresse ou le mot de passe est incorrect, 403 si l'adresse n'est pas "
                    + "confirmée, 429 après trop d'échecs.")
    TokenResponse login(@Valid @RequestBody PasswordLoginRequest request) {
        return TokenResponse.from(accountService.login(request.email(), request.password()));
    }

    @PostMapping("/forgot-password")
    @ResponseStatus(HttpStatus.ACCEPTED)
    @Operation(summary = "Demander un lien de réinitialisation",
            description = "Envoie un lien si l'adresse a un compte (un envoi par minute au plus). Toujours 202.")
    void forgotPassword(@Valid @RequestBody EmailRequest request) {
        accountService.requestPasswordReset(request.email());
    }

    @PostMapping("/reset-password")
    @Operation(summary = "Choisir un nouveau mot de passe",
            description = "Remplace le mot de passe, ferme les autres sessions et délivre de nouveaux jetons. "
                    + "400 si le lien est invalide ou le mot de passe refusé.")
    TokenResponse resetPassword(@Valid @RequestBody ResetPasswordRequest request) {
        return TokenResponse.from(accountService.resetPassword(request.token(), request.password()));
    }
}
