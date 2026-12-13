package com.scope.identity.internal.api;

import com.scope.identity.CurrentUser;
import com.scope.identity.internal.api.AuthDtos.MeResponse;
import com.scope.identity.internal.api.AuthDtos.UpdateSettingsRequest;
import com.scope.identity.internal.application.AuthenticationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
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
    @Operation(summary = "Mon profil", description = "Identifiant, e-mail, prénom Google et réglages (nom affiché, langue).")
    MeResponse me() {
        return MeResponse.from(authenticationService.profile(currentUser.id()));
    }

    @PutMapping("/settings")
    @Operation(summary = "Modifier mes réglages", description = "Nom du message d'accueil et langue de l'interface.")
    MeResponse updateSettings(@Valid @RequestBody UpdateSettingsRequest request) {
        return MeResponse.from(authenticationService.updateSettings(
                currentUser.id(), request.displayName(), request.language()));
    }
}
