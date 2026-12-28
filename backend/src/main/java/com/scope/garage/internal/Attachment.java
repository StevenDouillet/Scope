package com.scope.garage.internal;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;
import java.util.UUID;
import org.springframework.data.domain.Persistable;

/** Lien entre un fichier et l'élément du garage qu'il illustre ; un fichier n'a qu'un seul lien. */
@Entity
@Table(name = "garage_attachments")
class Attachment implements Persistable<UUID> {

    @Id
    @Column(name = "file_id")
    private UUID fileId;

    @Column(name = "owner_id", nullable = false, updatable = false)
    private UUID ownerId;

    @Column(name = "vehicle_id", nullable = false, updatable = false)
    private UUID vehicleId;

    @Enumerated(EnumType.STRING)
    @Column(name = "target_type", nullable = false, updatable = false)
    private AttachmentTarget targetType;

    @Column(name = "target_id", nullable = false, updatable = false)
    private UUID targetId;

    @Column(name = "position", nullable = false)
    private int position;

    /** L'identifiant est fourni : JPA doit savoir qu'il s'agit d'un ajout. */
    @Transient
    private boolean created;

    /** Réservé à JPA. */
    protected Attachment() {
    }

    Attachment(UUID fileId, Vehicle vehicle, AttachmentTarget targetType, UUID targetId, int position) {
        this.fileId = fileId;
        this.ownerId = vehicle.getOwnerId();
        this.vehicleId = vehicle.getId();
        this.targetType = targetType;
        this.targetId = targetId;
        this.position = position;
        this.created = true;
    }

    @Override
    public UUID getId() {
        return fileId;
    }

    @Override
    public boolean isNew() {
        return created;
    }

    UUID getTargetId() {
        return targetId;
    }

    int getPosition() {
        return position;
    }

    void placeAt(int newPosition) {
        this.position = newPosition;
    }
}
