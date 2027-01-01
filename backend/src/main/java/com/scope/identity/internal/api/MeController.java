package com.scope.identity.internal.api;

import com.scope.identity.CurrentUser;
import com.scope.identity.internal.api.AuthDtos.CustomizeThemeRequest;
import com.scope.identity.internal.api.AuthDtos.MeResponse;
import com.scope.identity.internal.api.AuthDtos.UpdateSettingsRequest;
import com.scope.identity.internal.application.AuthenticationService;
import com.scope.identity.internal.domain.Theme;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Profil de l'utilisateur connecté. */
@RestController
@RequestMapping("/api/v1/me")
@Tag(name = "Authentification")
class MeController {

    private final AuthenticationService authenticationService;
    private final CurrentUser currentUser;

    MeController(AuthenticationService authenticationService, CurrentUser currentUser) {
        this.authenticationService = authenticationService;
        this.currentUser = currentUser;
    }

    @GetMapping
    @Operation(summary = "Mon profil", description = "Identifiant, e-mail, prénom Google et réglages.")
    MeResponse me() {
        return MeResponse.from(authenticationService.profile(currentUser.id()));
    }

    @PutMapping("/settings")
    @Operation(summary = "Modifier mes réglages", description = "Nom du message d'accueil, langue et thème.")
    MeResponse updateSettings(@Valid @RequestBody UpdateSettingsRequest request) {
        return MeResponse.from(authenticationService.updateSettings(
                currentUser.id(), request.displayName(), request.language(), request.theme()));
    }

    @PutMapping("/themes/{theme}")
    @Operation(summary = "Retoucher un thème pour moi seul",
            description = "Remplace mes retouches de ce thème. Sans aucune, il retrouve son aspect d'origine.")
    MeResponse customizeTheme(@PathVariable Theme theme, @Valid @RequestBody CustomizeThemeRequest request) {
        return MeResponse.from(authenticationService.customizeTheme(currentUser.id(), theme, request.toStyle()));
    }
}
