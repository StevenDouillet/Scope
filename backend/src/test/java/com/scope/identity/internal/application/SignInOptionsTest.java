package com.scope.identity.internal.application;

import com.scope.identity.internal.domain.SignInSettings;
import com.scope.identity.internal.infrastructure.SignInSettingsRepository;
import com.scope.identity.internal.security.AuthProperties;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNoException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.BDDMockito.given;

@ExtendWith(MockitoExtension.class)
@DisplayName("Moyens de connexion ouverts")
class SignInOptionsTest {

    private static final Instant NOW = Instant.parse("2026-12-15T10:00:00Z");

    @Mock
    private SignInSettingsRepository settings;

    private SignInOptions options(List<String> googleClientIds) {
        return new SignInOptions(settings, new AuthProperties(googleClientIds, "scope", null, null, null));
    }

    @Nested
    @DisplayName("Connexion Google")
    class Google {

        @Test
        @DisplayName("Est ouverte dès qu'un client ID est configuré")
        void shouldFollowConfiguration() {
            assertThat(options(List.of("client-id")).isGoogleEnabled()).isTrue();
            assertThat(options(List.of(" ")).isGoogleEnabled()).isFalse();
        }
    }

    @Nested
    @DisplayName("Comptes par e-mail")
    class PasswordAccounts {

        @Test
        @DisplayName("Suivent le réglage en base")
        void shouldFollowStoredSetting() {
            // Given
            given(settings.findById(SignInSettings.SINGLETON_ID)).willReturn(Optional.of(new SignInSettings(true, NOW)));

            // When / Then
            assertThat(options(List.of()).isPasswordAccountsEnabled()).isTrue();
            assertThatNoException().isThrownBy(() -> options(List.of()).requirePasswordAccounts());
        }

        @Test
        @DisplayName("Sont refusés quand le réglage les ferme")
        void shouldRefuseWhenClosed() {
            // Given
            given(settings.findById(SignInSettings.SINGLETON_ID)).willReturn(Optional.of(new SignInSettings(false, NOW)));

            // When / Then
            assertThatThrownBy(() -> options(List.of()).requirePasswordAccounts())
                    .isInstanceOf(PasswordAccountsDisabledException.class);
        }

        @Test
        @DisplayName("Sont fermés si la ligne de réglage manque")
        void shouldBeClosedWithoutSetting() {
            // Given
            given(settings.findById(SignInSettings.SINGLETON_ID)).willReturn(Optional.empty());

            // When / Then
            assertThat(options(List.of()).isPasswordAccountsEnabled()).isFalse();
        }
    }
}
