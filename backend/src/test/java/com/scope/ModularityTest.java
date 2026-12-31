package com.scope;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.modulith.core.ApplicationModules;
import org.springframework.modulith.docs.Documenter;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("Architecture modulaire")
class ModularityTest {

    private final ApplicationModules modules = ApplicationModules.of(ScopeApplication.class);

    @Nested
    @DisplayName("Frontières des modules")
    class Boundaries {

        @Test
        @DisplayName("Les modules respectent leurs frontières")
        void shouldRespectModuleBoundaries() {
            modules.verify();
        }

        @Test
        @DisplayName("Les modules attendus sont détectés")
        void shouldDetectExpectedModules() {
            assertThat(modules.stream().map(module -> module.getIdentifier().toString()))
                    .contains("calendar", "energy", "files", "garage", "identity", "jobsearch", "modules", "projects",
                            "shared", "shortcuts", "system", "tasks", "weather", "workitems");
        }
    }

    @Nested
    @DisplayName("Documentation")
    class Documentation {

        @Test
        @DisplayName("Génère les diagrammes et la fiche de chaque module")
        void shouldWriteModuleDocumentation() {
            new Documenter(modules).writeDocumentation();
        }
    }
}
