package com.scope.shortcuts.internal;

import com.scope.shortcuts.internal.ShortcutDtos.CreateShortcutRequest;
import com.scope.shortcuts.internal.ShortcutDtos.ShortcutResponse;
import java.time.Clock;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Cas d'usage de la page Raccourcis, toujours limités aux raccourcis de l'utilisateur connecté. */
@Service
class ShortcutService {

    private final ShortcutRepository shortcuts;
    private final Clock clock;

    ShortcutService(ShortcutRepository shortcuts, Clock clock) {
        this.shortcuts = shortcuts;
        this.clock = clock;
    }

    /** Raccourcis dans l'ordre choisi par l'utilisateur. */
    @Transactional(readOnly = true)
    List<ShortcutResponse> list(UUID ownerId) {
        return shortcuts.findByOwnerIdOrderByPosition(ownerId).stream().map(ShortcutService::toResponse).toList();
    }

    /** Ajoute un raccourci en fin de liste. */
    @Transactional
    ShortcutResponse create(UUID ownerId, CreateShortcutRequest request) {
        var position = shortcuts.findByOwnerIdOrderByPosition(ownerId).size();
        var shortcut = Shortcut.create(ownerId, request.name(), request.url(), position, clock.instant());
        return toResponse(shortcuts.save(shortcut));
    }

    /** Supprime un raccourci et resserre les positions suivantes. */
    @Transactional
    void delete(UUID ownerId, UUID id) {
        var shortcut = shortcuts.findByIdAndOwnerId(id, ownerId)
                .orElseThrow(() -> new ShortcutNotFoundException(id));
        shortcuts.delete(shortcut);
        var remaining = shortcuts.findByOwnerIdOrderByPosition(ownerId).stream()
                .filter(candidate -> !candidate.getId().equals(id))
                .toList();
        renumber(remaining);
    }

    /**
     * Applique l'ordre envoyé après un glisser-déposer. Les identifiants inconnus
     * sont ignorés et les raccourcis absents de la liste gardent leur ordre relatif,
     * à la suite : une liste incomplète ne perd ni ne duplique aucun raccourci.
     *
     * @return raccourcis dans le nouvel ordre
     */
    @Transactional
    List<ShortcutResponse> reorder(UUID ownerId, List<UUID> ids) {
        var byId = new LinkedHashMap<UUID, Shortcut>();
        shortcuts.findByOwnerIdOrderByPosition(ownerId).forEach(shortcut -> byId.put(shortcut.getId(), shortcut));
        List<Shortcut> ordered = new ArrayList<>();
        for (var id : ids) {
            var shortcut = byId.remove(id);
            if (shortcut != null) {
                ordered.add(shortcut);
            }
        }
        ordered.addAll(byId.values());
        renumber(ordered);
        return ordered.stream()
                .sorted(Comparator.comparingInt(Shortcut::getPosition))
                .map(ShortcutService::toResponse)
                .toList();
    }

    private static void renumber(List<Shortcut> ordered) {
        for (int i = 0; i < ordered.size(); i++) {
            ordered.get(i).moveTo(i);
        }
    }

    private static ShortcutResponse toResponse(Shortcut shortcut) {
        return new ShortcutResponse(shortcut.getId(), shortcut.getName(), shortcut.getUrl());
    }
}
