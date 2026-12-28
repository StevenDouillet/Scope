package com.scope.garage.internal;

import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/** Accès aux pièces jointes, toujours filtré par propriétaire. */
interface AttachmentRepository extends JpaRepository<Attachment, UUID> {

    List<Attachment> findByOwnerIdAndTargetTypeAndTargetIdInOrderByPosition(
            UUID ownerId, AttachmentTarget targetType, Collection<UUID> targetIds);

    List<Attachment> findByOwnerIdAndVehicleId(UUID ownerId, UUID vehicleId);
}
