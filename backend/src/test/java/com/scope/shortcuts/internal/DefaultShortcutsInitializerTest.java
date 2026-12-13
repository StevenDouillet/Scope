package com.scope.shortcuts.internal;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
@DisplayName("Raccourcis par défaut")
class DefaultShortcutsInitializerTest {

    @Mock
    private ShortcutRepository repository;

    @Nested
    @DisplayName("Première connexion")
    class Initialize {

        @Test
        @DisplayName("Crée les huit raccourcis de l'application existante, dans l'ordre")
        @SuppressWarnings("unchecked")
        void shouldCreateDefaultShortcuts() {
            // Given
            var userId = UUID.randomUUID();
            var initializer = new DefaultShortcutsInitializer(repository,
                    Clock.fixed(Instant.parse("2026-12-14T10:00:00Z"), ZoneOffset.UTC));

            // When
            initializer.initialize(userId);

            // Then
            ArgumentCaptor<Iterable<Shortcut>> saved = ArgumentCaptor.forClass(Iterable.class);
            verify(repository).saveAll(saved.capture());
            List<Shortcut> shortcuts = new ArrayList<>();
            saved.getValue().forEach(shortcuts::add);
            assertThat(shortcuts).extracting(Shortcut::getName).containsExactly(
                    "Gmail", "Agenda", "Drive", "Claude", "GitHub", "YouTube", "Netflix", "Maps");
            assertThat(shortcuts).extracting(Shortcut::getPosition).containsExactly(0, 1, 2, 3, 4, 5, 6, 7);
            assertThat(shortcuts).allMatch(shortcut -> shortcut.getOwnerId().equals(userId));
        }
    }
}
