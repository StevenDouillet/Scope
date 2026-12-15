package com.scope.identity.internal.api;

import com.scope.identity.internal.application.AccountLockedException;
import com.scope.identity.internal.application.AccountService;
import com.scope.identity.internal.application.PasswordAccountsDisabledException;
import com.scope.identity.internal.application.EmailNotVerifiedException;
import com.scope.identity.internal.application.InvalidCredentialsException;
import com.scope.identity.internal.application.InvalidEmailLinkException;
import com.scope.identity.internal.application.MailDeliveryException;
import com.scope.identity.internal.application.TokenPair;
import com.scope.identity.internal.application.WeakPasswordException;
import com.scope.identity.internal.security.SecurityTestConfiguration;
import java.time.Instant;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.mail.MailSendException;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

@WebMvcTest(AccountController.class)
@Import(SecurityTestConfiguration.class)
@DisplayName("API des comptes par e-mail")
class AccountControllerTest {

    private static final Instant EXPIRES = Instant.parse("2026-12-14T10:15:00Z");
    private static final TokenPair TOKENS = new TokenPair("access", EXPIRES, "refresh", EXPIRES.plusSeconds(3600));

    @Autowired
    private MockMvcTester mvc;

    @MockitoBean
    private AccountService accountService;

    private MvcTestResult post(String path, String json) {
        return mvc.post().uri("/api/v1/auth" + path).contentType(MediaType.APPLICATION_JSON).content(json).exchange();
    }

    @Nested
    @DisplayName("POST /api/v1/auth/register")
    class Register {

        @Test
        @DisplayName("Répond 202 sans authentification préalable")
        void shouldAccept() {
            // When
            var result = post("/register",
                    "{\"email\":\"steven@example.com\",\"password\":\"un mot de passe\",\"language\":\"fr\"}");

            // Then
            assertThat(result).hasStatus(202);
            verify(accountService).register("steven@example.com", "un mot de passe", "fr");
        }

        @Test
        @DisplayName("Répond 400 sur une adresse mal formée, sans appeler le service")
        void shouldValidateEmail() {
            // When
            var result = post("/register", "{\"email\":\"pas-une-adresse\",\"password\":\"x\",\"language\":\"fr\"}");

            // Then
            assertThat(result).hasStatus(400);
            verifyNoInteractions(accountService);
        }

        @Test
        @DisplayName("Répond 400 avec un type stable si le mot de passe est refusé")
        void shouldReportWeakPassword() {
            // Given
            willThrow(new WeakPasswordException()).given(accountService)
                    .register("steven@example.com", "court", "fr");

            // When
            var result = post("/register", "{\"email\":\"steven@example.com\",\"password\":\"court\",\"language\":\"fr\"}");

            // Then
            assertThat(result).hasStatus(400);
            assertThat(result).bodyJson().extractingPath("$.type").isEqualTo("urn:scope:problem:weak-password");
        }

        @Test
        @DisplayName("Répond 503 si l'e-mail ne part pas, sans détail technique")
        void shouldReportMailFailure() {
            // Given
            willThrow(new MailDeliveryException(new MailSendException("smtp.example.com refuse steven@example.com")))
                    .given(accountService).register(anyString(), anyString(), anyString());

            // When
            var result = post("/register",
                    "{\"email\":\"steven@example.com\",\"password\":\"un mot de passe\",\"language\":\"fr\"}");

            // Then
            assertThat(result).hasStatus(503);
            assertThat(result).bodyJson().extractingPath("$.type").isEqualTo("urn:scope:problem:mail-unavailable");
            assertThat(result).bodyText().doesNotContain("smtp.example.com");
        }
    }

    @Nested
    @DisplayName("POST /api/v1/auth/login")
    class Login {

        @Test
        @DisplayName("Délivre les jetons")
        void shouldReturnTokens() {
            // Given
            given(accountService.login("steven@example.com", "un mot de passe")).willReturn(TOKENS);

            // When
            var result = post("/login", "{\"email\":\"steven@example.com\",\"password\":\"un mot de passe\"}");

            // Then
            assertThat(result).hasStatusOk();
            assertThat(result).bodyJson().extractingPath("$.refreshToken").isEqualTo("refresh");
        }

        @Test
        @DisplayName("Répond 401 sur des identifiants invalides")
        void shouldRejectInvalidCredentials() {
            // Given
            given(accountService.login(anyString(), anyString())).willThrow(new InvalidCredentialsException());

            // When
            var result = post("/login", "{\"email\":\"steven@example.com\",\"password\":\"faux\"}");

            // Then
            assertThat(result).hasStatus(401);
            assertThat(result).bodyJson().extractingPath("$.type").isEqualTo("urn:scope:problem:invalid-credentials");
        }

        @Test
        @DisplayName("Répond 403 si l'adresse n'est pas confirmée")
        void shouldReportUnverifiedAddress() {
            // Given
            given(accountService.login(anyString(), anyString())).willThrow(new EmailNotVerifiedException());

            // When
            var result = post("/login", "{\"email\":\"steven@example.com\",\"password\":\"un mot de passe\"}");

            // Then
            assertThat(result).hasStatus(403);
            assertThat(result).bodyJson().extractingPath("$.type").isEqualTo("urn:scope:problem:email-not-verified");
        }

        @Test
        @DisplayName("Répond 429 quand la connexion est bloquée")
        void shouldReportLockedAccount() {
            // Given
            given(accountService.login(anyString(), anyString())).willThrow(new AccountLockedException());

            // When
            var result = post("/login", "{\"email\":\"steven@example.com\",\"password\":\"un mot de passe\"}");

            // Then
            assertThat(result).hasStatus(429);
            assertThat(result).bodyJson().extractingPath("$.type").isEqualTo("urn:scope:problem:account-locked");
        }
    }

    @Nested
    @DisplayName("Liens reçus par e-mail")
    class EmailLinks {

        @Test
        @DisplayName("POST /verify-email délivre les jetons")
        void shouldVerifyEmail() {
            // Given
            given(accountService.confirmEmail("jeton")).willReturn(TOKENS);

            // When
            var result = post("/verify-email", "{\"token\":\"jeton\"}");

            // Then
            assertThat(result).hasStatusOk();
            assertThat(result).bodyJson().extractingPath("$.accessToken").isEqualTo("access");
        }

        @Test
        @DisplayName("POST /reset-password répond 400 sur un lien invalide")
        void shouldRejectInvalidResetLink() {
            // Given
            given(accountService.resetPassword("vieux", "nouveau mot de passe"))
                    .willThrow(new InvalidEmailLinkException());

            // When
            var result = post("/reset-password", "{\"token\":\"vieux\",\"password\":\"nouveau mot de passe\"}");

            // Then
            assertThat(result).hasStatus(400);
            assertThat(result).bodyJson().extractingPath("$.type").isEqualTo("urn:scope:problem:invalid-link");
        }

        @Test
        @DisplayName("POST /forgot-password répond toujours 202")
        void shouldAcceptForgotPassword() {
            // When
            var result = post("/forgot-password", "{\"email\":\"inconnu@example.com\"}");

            // Then
            assertThat(result).hasStatus(202);
            verify(accountService).requestPasswordReset("inconnu@example.com");
        }

        @Test
        @DisplayName("POST /resend-verification répond toujours 202")
        void shouldAcceptResendVerification() {
            // When
            var result = post("/resend-verification", "{\"email\":\"steven@example.com\"}");

            // Then
            assertThat(result).hasStatus(202);
            verify(accountService).resendVerification("steven@example.com");
        }
    }

    @Test
    @DisplayName("Répond 403 password-accounts-disabled quand les comptes par e-mail sont fermés")
    void shouldRefuseWhenPasswordAccountsDisabled() {
        // Given
        willThrow(new PasswordAccountsDisabledException()).given(accountService).login("steven@example.com", "x");

        // When
        var result = post("/login", "{\"email\":\"steven@example.com\",\"password\":\"x\"}");

        // Then
        assertThat(result).hasStatus(403);
        assertThat(result).bodyJson().extractingPath("$.type")
                .isEqualTo("urn:scope:problem:password-accounts-disabled");
    }
}
