package com.scope.identity.internal.application;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("Politique des mots de passe")
class PasswordPolicyTest {

    @Test
    @DisplayName("Accepte dix caractères")
    void shouldAcceptTenCharacters() {
        // When / Then
        assertThatCode(() -> PasswordPolicy.check("abcdefghij")).doesNotThrowAnyException();
    }

    @Test
    @DisplayName("Refuse moins de dix caractères, espaces autour non comptés")
    void shouldRejectShortPassword() {
        // When / Then
        assertThatThrownBy(() -> PasswordPolicy.check("   abcdefghi   ")).isInstanceOf(WeakPasswordException.class);
    }

    @Test
    @DisplayName("Refuse plus de 72 octets, limite de BCrypt")
    void shouldRejectPasswordBeyondBcryptLimit() {
        // Given : 37 caractères accentués = 74 octets en UTF-8
        var password = "é".repeat(37);

        // When / Then
        assertThatThrownBy(() -> PasswordPolicy.check(password)).isInstanceOf(WeakPasswordException.class);
    }
}
