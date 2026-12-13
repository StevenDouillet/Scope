package com.scope.shortcuts.internal;

import com.scope.shortcuts.internal.ShortcutDtos.CreateShortcutRequest;
import com.scope.shortcuts.internal.ShortcutDtos.ShortcutResponse;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("Service des raccourcis")
class ShortcutServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-14T10:00:00Z");
    private static final UUID OWNER = UUID.randomUUID();

    @Mock
    private ShortcutRepository repository;

    private ShortcutService service;
    private final List<Shortcut> stored = new ArrayList<>();

    @BeforeEach
    void setUp() {
        service = new ShortcutService(repository, Clock.fixed(NOW, ZoneOffset.UTC));
        for (var name : List.of("Gmail", "Agenda", "Drive")) {
            stored.add(Shortcut.create(OWNER, name, name.toLowerCase() + ".com", stored.size(), NOW));
        }
        given(repository.findByOwnerIdOrderByPosition(OWNER)).willAnswer(invocation -> List.copyOf(stored));
        given(repository.save(any(Shortcut.class))).willAnswer(invocation -> invocation.getArgument(0));
    }

    private Shortcut named(String name) {
        return stored.stream().filter(s -> s.getName().equals(name)).findFirst().orElseThrow();
    }

    @Nested
    @DisplayName("Ajout")
    class Create {

        @Test
        @DisplayName("Ajoute en fin de liste avec une adresse complétée")
        void shouldAppendWithNormalizedUrl() {
            // When
            var created = service.create(OWNER, new CreateShortcutRequest(" Claude ", "claude.ai"));

            // Then
            assertThat(created.name()).isEqualTo("Claude");
            assertThat(created.url()).isEqualTo("https://claude.ai");
            verify(repository).save(any(Shortcut.class));
        }
    }

    @Nested
    @DisplayName("Réordonnancement")
    class Reorder {

        @Test
        @DisplayName("Applique l'ordre reçu")
        void shouldApplyOrder() {
            // When
            var result = service.reorder(OWNER, List.of(named("Drive").getId(), named("Gmail").getId(),
                    named("Agenda").getId()));

            // Then
            assertThat(result).extracting(ShortcutResponse::name).containsExactly("Drive", "Gmail", "Agenda");
            assertThat(named("Drive").getPosition()).isZero();
        }

        @Test
        @DisplayName("Ignore les inconnus et garde les oubliés à la suite, sans perte ni doublon")
        void shouldTolerateIncompleteList() {
            // When
            var result = service.reorder(OWNER, List.of(UUID.randomUUID(), named("Drive").getId(),
                    named("Drive").getId()));

            // Then
            assertThat(result).extracting(ShortcutResponse::name).containsExactly("Drive", "Gmail", "Agenda");
        }
    }

    @Nested
    @DisplayName("Suppression")
    class Delete {

        @Test
        @DisplayName("Resserre les positions suivantes")
        void shouldRenumberFollowing() {
            // Given
            var gmail = named("Gmail");
            given(repository.findByIdAndOwnerId(gmail.getId(), OWNER)).willReturn(Optional.of(gmail));

            // When
            service.delete(OWNER, gmail.getId());

            // Then
            verify(repository).delete(gmail);
            assertThat(named("Agenda").getPosition()).isZero();
            assertThat(named("Drive").getPosition()).isEqualTo(1);
        }

        @Test
        @DisplayName("Ne supprime rien si le raccourci appartient à un autre utilisateur")
        void shouldNotDeleteOthersShortcut() {
            var id = UUID.randomUUID();
            given(repository.findByIdAndOwnerId(id, OWNER)).willReturn(Optional.empty());

            assertThatThrownBy(() -> service.delete(OWNER, id)).isInstanceOf(ShortcutNotFoundException.class);
            verify(repository, never()).delete(any(Shortcut.class));
        }
    }
}
