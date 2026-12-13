package com.scope.shortcuts.internal;

import com.scope.shared.WebUrl;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.UUID;

/** Contrats JSON de l'API des raccourcis. */
final class ShortcutDtos {

    /** Limite de raccourcis dans une demande de réordonnancement. */
    static final int MAX_SHORTCUTS = 500;

    private ShortcutDtos() {
    }

    @Schema(description = "Nouveau raccourci, ajouté en fin de liste")
    record CreateShortcutRequest(
            @NotBlank @Size(max = Shortcut.MAX_NAME_LENGTH) String name,
            @Schema(description = "Adresse, complétée en https:// si besoin")
            @NotBlank @Size(max = Shortcut.MAX_URL_LENGTH) @WebUrl String url) {
    }

    @Schema(description = "Nouvel ordre des raccourcis")
    record ReorderShortcutsRequest(
            @Schema(description = "Identifiants dans l'ordre voulu")
            @NotNull @Size(max = MAX_SHORTCUTS) List<@NotNull UUID> ids) {
    }

    @Schema(description = "Raccourci")
    record ShortcutResponse(UUID id, String name, String url) {
    }
}
