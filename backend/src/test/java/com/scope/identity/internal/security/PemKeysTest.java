package com.scope.identity.internal.security;

import java.util.Base64;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("Lecture des clés PEM")
class PemKeysTest {

    private final TestJwtKeys keys = new TestJwtKeys();

    private static String pem(String type, byte[] der) {
        return "-----BEGIN " + type + "-----\n"
                + Base64.getMimeEncoder(64, "\n".getBytes()).encodeToString(der)
                + "\n-----END " + type + "-----\n";
    }

    @Nested
    @DisplayName("Clés valides")
    class ValidKeys {

        @Test
        @DisplayName("Lit une paire PEM sur plusieurs lignes")
        void shouldReadMultilinePem() {
            // Given
            var privatePem = pem("PRIVATE KEY", keys.privateKey().getEncoded());
            var publicPem = pem("PUBLIC KEY", keys.publicKey().getEncoded());

            // When / Then
            assertThat(PemKeys.privateKey(privatePem)).isEqualTo(keys.privateKey());
            assertThat(PemKeys.publicKey(publicPem)).isEqualTo(keys.publicKey());
        }

        @Test
        @DisplayName("Accepte les \\n littéraux d'un fichier .env")
        void shouldReadEscapedNewlines() {
            // Given
            var publicPem = pem("PUBLIC KEY", keys.publicKey().getEncoded()).replace("\n", "\\n");

            // When / Then
            assertThat(PemKeys.publicKey(publicPem)).isEqualTo(keys.publicKey());
        }
    }

    @Nested
    @DisplayName("Clés invalides")
    class InvalidKeys {

        @Test
        @DisplayName("Signale une clé illisible sans en afficher le contenu")
        void shouldRejectGarbage() {
            assertThatThrownBy(() -> PemKeys.privateKey("pas une clé"))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("JWT_PRIVATE_KEY")
                    .hasMessageNotContaining("pas une clé");
        }
    }
}
