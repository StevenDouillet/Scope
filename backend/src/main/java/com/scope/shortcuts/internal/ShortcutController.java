package com.scope.shortcuts.internal;

import com.scope.identity.CurrentUser;
import com.scope.shortcuts.internal.ShortcutDtos.CreateShortcutRequest;
import com.scope.shortcuts.internal.ShortcutDtos.ReorderShortcutsRequest;
import com.scope.shortcuts.internal.ShortcutDtos.ShortcutResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** API de la page Raccourcis. */
@RestController
@RequestMapping("/api/v1/shortcuts")
@Tag(name = "Raccourcis", description = "Raccourcis vers des sites, dans l'ordre choisi")
class ShortcutController {

    private final ShortcutService service;
    private final CurrentUser currentUser;

    ShortcutController(ShortcutService service, CurrentUser currentUser) {
        this.service = service;
        this.currentUser = currentUser;
    }

    @GetMapping
    @Operation(summary = "Lister mes raccourcis", description = "Dans l'ordre choisi ; les neuf premiers répondent à Alt+1…9.")
    List<ShortcutResponse> list() {
        return service.list(currentUser.id());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Ajouter un raccourci", description = "Ajouté en fin de liste ; adresse http(s) seulement.")
    ShortcutResponse create(@Valid @RequestBody CreateShortcutRequest request) {
        return service.create(currentUser.id(), request);
    }

    @PutMapping("/order")
    @Operation(summary = "Réordonner mes raccourcis", description = "Renvoie la liste dans le nouvel ordre.")
    List<ShortcutResponse> reorder(@Valid @RequestBody ReorderShortcutsRequest request) {
        return service.reorder(currentUser.id(), request.ids());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Supprimer un raccourci")
    void delete(@PathVariable UUID id) {
        service.delete(currentUser.id(), id);
    }
}
