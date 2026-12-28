package com.scope.modules.internal;

import com.scope.identity.CurrentUser;
import com.scope.modules.AppModule;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** API de la section Modules des Réglages. */
@RestController
@RequestMapping("/api/v1/modules")
@Tag(name = "Modules", description = "Activation des modules de l'application, par utilisateur")
class ModuleController {

    private final ModuleService service;
    private final CurrentUser currentUser;

    ModuleController(ModuleService service, CurrentUser currentUser) {
        this.service = service;
        this.currentUser = currentUser;
    }

    @GetMapping
    @Operation(summary = "Lister les modules", description = "Tous les modules, activés ou non.")
    List<ModuleState> list() {
        return service.list(currentUser.id());
    }

    @PutMapping("/{module}")
    @Operation(summary = "Activer ou désactiver un module",
            description = "Désactivé, un module est masqué partout ; ses données sont conservées.")
    List<ModuleState> change(@PathVariable AppModule module, @Valid @RequestBody ChangeModuleRequest request) {
        return service.change(currentUser.id(), module, request.enabled());
    }

    /**
     * @param enabled nouvel état
     */
    record ChangeModuleRequest(@NotNull Boolean enabled) {
    }
}
