package com.scope.modules.internal;

import com.scope.modules.AppModule;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/** Accès aux choix de modules, toujours filtré par propriétaire. */
interface ModuleSettingRepository extends JpaRepository<ModuleSetting, UUID> {

    List<ModuleSetting> findByOwnerId(UUID ownerId);

    Optional<ModuleSetting> findByOwnerIdAndModule(UUID ownerId, AppModule module);
}
