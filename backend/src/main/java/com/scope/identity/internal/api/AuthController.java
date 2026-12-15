package com.scope.identity.internal.api;

import com.scope.identity.internal.api.AuthDtos.GoogleLoginRequest;
import com.scope.identity.internal.api.AuthDtos.RefreshTokenRequest;
import com.scope.identity.internal.api.AuthDtos.SignInOptionsResponse;
import com.scope.identity.internal.api.AuthDtos.TokenResponse;
import com.scope.identity.internal.application.AuthenticationService;
import com.scope.identity.internal.application.SignInOptions;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Connexion Google, renouvellement et déconnexion. Routes publiques. Comptes par e-mail : {@link AccountController}. */
@RestController
@RequestMapping("/api/v1/auth")
@Tag(name = "Authentification", description = "Connexion Google SSO et jetons de Scope (ADR 0004)")
class AuthController {

    private final AuthenticationService authenticationService;
    private final SignInOptions signInOptions;

    AuthController(AuthenticationService authenticationService, SignInOptions signInOptions) {
        this.authenticationService = authenticationService;
        this.signInOptions = signInOptions;
    }

    @GetMapping("/options")
    @Operation(summary = "Moyens de connexion ouverts",
            description = "Indique si la connexion Google est configurée et si les comptes par e-mail "
                    + "(inscription, mot de passe) sont ouverts. Le second point se règle en base "
                    + "(table sign_in_settings).")
    SignInOptionsResponse options() {
        return new SignInOptionsResponse(signInOptions.isGoogleEnabled(), signInOptions.isPasswordAccountsEnabled());
    }

    @PostMapping("/google")
    @Operation(summary = "Se connecter avec Google",
            description = "Vérifie l'ID token Google et le nonce, puis délivre les jetons. Crée le compte à la "
                    + "première connexion, ou rattache le compte Google à un compte de même adresse. "
                    + "401 si le jeton est invalide.")
    TokenResponse loginWithGoogle(@Valid @RequestBody GoogleLoginRequest request) {
        return TokenResponse.from(authenticationService.loginWithGoogle(request.idToken(), request.nonce()));
    }

    @PostMapping("/refresh")
    @Operation(summary = "Renouveler les jetons",
            description = "Échange un refresh token contre une nouvelle paire. L'ancien devient inutilisable. "
                    + "401 si le jeton est inconnu, expiré ou déjà utilisé.")
    TokenResponse refresh(@Valid @RequestBody RefreshTokenRequest request) {
        return TokenResponse.from(authenticationService.refresh(request.refreshToken()));
    }

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Se déconnecter", description = "Révoque le refresh token. Toujours 204.")
    void logout(@Valid @RequestBody RefreshTokenRequest request) {
        authenticationService.logout(request.refreshToken());
    }
}
