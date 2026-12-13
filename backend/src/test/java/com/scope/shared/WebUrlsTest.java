package com.scope.shared;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("Adresses web")
class WebUrlsTest {

    @Nested
    @DisplayName("Normalisation")
    class Normalize {

        @Test
        @DisplayName("Complète le schéma manquant comme l'application existante")
        void shouldAddHttps() {
            assertThat(WebUrls.normalize(" acme.fr/jobs ")).isEqualTo("https://acme.fr/jobs");
            assertThat(WebUrls.normalize("http://acme.fr")).isEqualTo("http://acme.fr");
            assertThat(WebUrls.normalize("")).isEmpty();
        }

        @Test
        @DisplayName("Neutralise un pseudo-schéma sans // en l'intégrant à une adresse https")
        void shouldNeutralizeSchemeWithoutSlashes() {
            assertThat(WebUrls.normalize("javascript:alert(1)")).isEqualTo("https://javascript:alert(1)");
        }

        @ParameterizedTest
        @ValueSource(strings = {"javascript://%0aalert(1)", "file:///etc/passwd", "ftp://acme.fr", "data://x"})
        @DisplayName("Refuse tout schéma autre que http(s)")
        void shouldRejectOtherSchemes(String input) {
            assertThat(WebUrls.isAcceptable(input)).isFalse();
            assertThatThrownBy(() -> WebUrls.normalize(input)).isInstanceOf(IllegalArgumentException.class);
        }
    }
}
