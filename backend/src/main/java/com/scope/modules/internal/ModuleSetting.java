package com.scope.modules.internal;

import com.scope.modules.AppModule;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/** Choix explicite d'un utilisateur pour un module. Sans ligne, le module est activé. */
@Entity
@Table(name = "module_settings")
class ModuleSetting {

    @Id
    private UUID id;

    @Column(name = "owner_id", nullable = false, updatable = false)
    private UUID ownerId;

    @Enumerated(EnumType.STRING)
    @Column(name = "module", nullable = false, updatable = false)
    private AppModule module;

    @Column(name = "enabled", nullable = false)
    private boolean enabled;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    /** Réservé à JPA. */
    protected ModuleSetting() {
    }

    ModuleSetting(UUID ownerId, AppModule module, boolean enabled, Instant now) {
        this.id = UUID.randomUUID();
        this.ownerId = ownerId;
        this.module = module;
        this.enabled = enabled;
        this.updatedAt = now;
    }

    AppModule getModule() {
        return module;
    }

    boolean isEnabled() {
        return enabled;
    }

    void change(boolean nowEnabled, Instant now) {
        this.enabled = nowEnabled;
        this.updatedAt = now;
    }
}
