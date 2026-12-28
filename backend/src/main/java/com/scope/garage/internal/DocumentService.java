package com.scope.garage.internal;

import com.scope.files.StoredFile;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Clock;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Documents d'un véhicule et leurs fichiers. */
@Service
class DocumentService {

    private final VehicleDocumentRepository documents;
    private final VehicleRepository vehicles;
    private final AttachmentService attachments;
    private final Clock clock;

    DocumentService(VehicleDocumentRepository documents, VehicleRepository vehicles, AttachmentService attachments,
            Clock clock) {
        this.documents = documents;
        this.vehicles = vehicles;
        this.attachments = attachments;
        this.clock = clock;
    }

    /**
     * Document et ses fichiers.
     *
     * @param state situation de l'échéance ; absente sans rappel, ou si un document plus récent le remplace
     */
    @Schema(description = "Document d'un véhicule")
    record DocumentView(
            UUID id,
            UUID vehicleId,
            DocumentKind kind,
            @Nullable String title,
            @Nullable String description,
            @Nullable LocalDate issuedOn,
            @Nullable LocalDate expiresOn,
            @Nullable Integer reminderDays,
            @Nullable DueItem state,
            List<StoredFile> files) {
    }

    /** Documents d'un véhicule, par nature puis du plus récent au plus ancien. */
    @Transactional(readOnly = true)
    List<DocumentView> list(UUID ownerId, UUID vehicleId, LocalDate today) {
        var vehicle = vehicles.require(ownerId, vehicleId);
        var owned = documents.findByOwnerIdAndVehicleId(ownerId, vehicleId);
        var current = DueService.currentDocuments(owned);
        var files = attachments.filesOf(ownerId, AttachmentTarget.DOCUMENT,
                owned.stream().map(VehicleDocument::getId).toList());
        return owned.stream()
                .sorted(Comparator.comparing(VehicleDocument::getKind)
                        .thenComparing(VehicleDocument::getCreatedAt, Comparator.reverseOrder()))
                .map(d -> new DocumentView(d.getId(), d.getVehicleId(), d.getKind(), d.getTitle(),
                        d.getDescription(), d.getIssuedOn(), d.getExpiresOn(), d.getReminderDays(),
                        vehicle.isInUse() && current.contains(d)
                                ? DueService.stateOf(d, vehicle, today).orElse(null)
                                : null,
                        files.getOrDefault(d.getId(), List.of())))
                .toList();
    }

    @Transactional
    UUID create(UUID ownerId, UUID vehicleId, DocumentDraft draft) {
        var vehicle = vehicles.require(ownerId, vehicleId);
        var saved = documents.saveAndFlush(new VehicleDocument(vehicle, draft, clock.instant()));
        attachments.replace(vehicle, AttachmentTarget.DOCUMENT, saved.getId(), draft.fileIds());
        return saved.getId();
    }

    @Transactional
    void update(UUID ownerId, UUID id, DocumentDraft draft) {
        var document = documents.require(ownerId, id);
        document.update(draft);
        attachments.replace(vehicles.require(ownerId, document.getVehicleId()), AttachmentTarget.DOCUMENT, id,
                draft.fileIds());
    }

    /** Supprime un document et ses fichiers. */
    @Transactional
    void delete(UUID ownerId, UUID id) {
        var document = documents.require(ownerId, id);
        attachments.deleteFor(ownerId, AttachmentTarget.DOCUMENT, id);
        documents.delete(document);
    }

    /**
     * Reporte l'alerte d'expiration.
     *
     * @param until date de retour de l'alerte, {@code null} pour lever le report
     */
    @Transactional
    void snooze(UUID ownerId, UUID id, @Nullable LocalDate until) {
        documents.require(ownerId, id).snooze(until);
    }
}
