package com.scope.garage.internal;

import com.scope.files.FileStorage;
import com.scope.files.StoredFile;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Component;

/** Photos et documents rattachés aux éléments du garage, dans la transaction de l'appelant. */
@Component
class AttachmentService {

    /** Limite de fichiers par élément. */
    static final int MAX_FILES = 40;

    private final AttachmentRepository attachments;
    private final FileStorage storage;

    AttachmentService(AttachmentRepository attachments, FileStorage storage) {
        this.attachments = attachments;
        this.storage = storage;
    }

    /**
     * Fichiers d'éléments de même nature, dans l'ordre choisi.
     *
     * @return fichiers par élément ; un élément sans fichier est absent
     */
    Map<UUID, List<StoredFile>> filesOf(UUID ownerId, AttachmentTarget type, Collection<UUID> targetIds) {
        if (targetIds.isEmpty()) {
            return Map.of();
        }
        var links = attachments.findByOwnerIdAndTargetTypeAndTargetIdInOrderByPosition(ownerId, type, targetIds);
        var files = storage.describe(ownerId, links.stream().map(Attachment::getId).toList());
        Map<UUID, List<StoredFile>> result = new HashMap<>();
        for (var link : links) {
            var file = files.get(link.getId());
            if (file != null) {
                result.computeIfAbsent(link.getTargetId(), id -> new ArrayList<>()).add(file);
            }
        }
        return result;
    }

    /**
     * Remplace les fichiers d'un élément. Ceux qui ne sont plus dans la liste sont supprimés
     * définitivement. Un fichier inconnu, d'un autre utilisateur ou déjà rattaché ailleurs est
     * ignoré.
     *
     * @param fileIds fichiers dans l'ordre voulu ; {@code null} pour ne rien changer
     */
    void replace(Vehicle vehicle, AttachmentTarget type, UUID targetId, @Nullable List<UUID> fileIds) {
        if (fileIds == null) {
            return;
        }
        var ownerId = vehicle.getOwnerId();
        var existing = attachments
                .findByOwnerIdAndTargetTypeAndTargetIdInOrderByPosition(ownerId, type, List.of(targetId)).stream()
                .collect(Collectors.toMap(Attachment::getId, Function.identity()));
        var wanted = new LinkedHashSet<>(fileIds);

        var added = wanted.stream().filter(id -> !existing.containsKey(id)).toList();
        var known = storage.describe(ownerId, added).keySet();
        var taken = added.isEmpty() ? Set.<UUID>of()
                : attachments.findAllById(added).stream().map(Attachment::getId).collect(Collectors.toSet());
        int position = 0;
        for (var id : wanted) {
            var link = existing.get(id);
            if (link != null) {
                link.placeAt(position++);
            } else if (known.contains(id) && !taken.contains(id)) {
                attachments.save(new Attachment(id, vehicle, type, targetId, position++));
            }
        }
        remove(ownerId, existing.values().stream().filter(link -> !wanted.contains(link.getId())).toList());
    }

    /** Supprime les fichiers d'un élément supprimé. */
    void deleteFor(UUID ownerId, AttachmentTarget type, UUID targetId) {
        remove(ownerId, attachments.findByOwnerIdAndTargetTypeAndTargetIdInOrderByPosition(
                ownerId, type, List.of(targetId)));
    }

    /** Supprime tous les fichiers d'un véhicule : photos, factures et documents. */
    void deleteForVehicle(UUID ownerId, UUID vehicleId) {
        remove(ownerId, attachments.findByOwnerIdAndVehicleId(ownerId, vehicleId));
    }

    private void remove(UUID ownerId, List<Attachment> links) {
        var ids = links.stream().map(link -> Objects.requireNonNull(link.getId())).toList();
        attachments.deleteAll(links);
        attachments.flush();
        storage.delete(ownerId, ids);
    }
}
