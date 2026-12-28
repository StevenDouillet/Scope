package com.scope.modules.internal;

import com.scope.modules.AppModule;
import com.scope.modules.ModuleActivation;
import java.time.Clock;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Lit et enregistre les modules activés de chaque utilisateur. */
@Service
class ModuleService implements ModuleActivation {

    private final ModuleSettingRepository settings;
    private final Clock clock;

    ModuleService(ModuleSettingRepository settings, Clock clock) {
        this.settings = settings;
        this.clock = clock;
    }

    @Override
    @Transactional(readOnly = true)
    public Set<AppModule> enabledFor(UUID ownerId) {
        var enabled = EnumSet.allOf(AppModule.class);
        settings.findByOwnerId(ownerId).stream()
                .filter(setting -> !setting.isEnabled())
                .forEach(setting -> enabled.remove(setting.getModule()));
        return enabled;
    }

    /** Tous les modules et leur état, dans l'ordre d'affichage. */
    @Transactional(readOnly = true)
    List<ModuleState> list(UUID ownerId) {
        var enabled = enabledFor(ownerId);
        return Stream.of(AppModule.values()).map(module -> new ModuleState(module, enabled.contains(module))).toList();
    }

    /** Active ou désactive un module. Aucune donnée du module n'est touchée. */
    @Transactional
    List<ModuleState> change(UUID ownerId, AppModule module, boolean enabled) {
        settings.findByOwnerIdAndModule(ownerId, module).ifPresentOrElse(
                setting -> setting.change(enabled, clock.instant()),
                () -> settings.saveAndFlush(new ModuleSetting(ownerId, module, enabled, clock.instant())));
        return list(ownerId);
    }
}
