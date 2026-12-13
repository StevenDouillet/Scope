package com.scope.shortcuts.internal;

import com.scope.identity.NewUserInitializer;
import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Component;

/** Raccourcis par défaut d'un nouvel utilisateur, identiques à l'application existante. */
@Component
class DefaultShortcutsInitializer implements NewUserInitializer {

    /** Nom et adresse, dans l'ordre d'affichage. */
    static final List<List<String>> DEFAULTS = List.of(
            List.of("Gmail", "https://mail.google.com"),
            List.of("Agenda", "https://calendar.google.com"),
            List.of("Drive", "https://drive.google.com"),
            List.of("Claude", "https://claude.ai"),
            List.of("GitHub", "https://github.com"),
            List.of("YouTube", "https://youtube.com"),
            List.of("Netflix", "https://netflix.com"),
            List.of("Maps", "https://maps.google.com"));

    private final ShortcutRepository shortcuts;
    private final Clock clock;

    DefaultShortcutsInitializer(ShortcutRepository shortcuts, Clock clock) {
        this.shortcuts = shortcuts;
        this.clock = clock;
    }

    @Override
    public void initialize(UUID userId) {
        var now = clock.instant();
        List<Shortcut> created = new ArrayList<>();
        for (int i = 0; i < DEFAULTS.size(); i++) {
            var entry = DEFAULTS.get(i);
            created.add(Shortcut.create(userId, entry.get(0), entry.get(1), i, now));
        }
        shortcuts.saveAll(created);
    }
}
