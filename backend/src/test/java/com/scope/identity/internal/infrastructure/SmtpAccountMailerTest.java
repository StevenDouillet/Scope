package com.scope.identity.internal.infrastructure;

import com.scope.identity.internal.application.MailDeliveryException;
import com.scope.identity.internal.security.AccountProperties;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import java.time.Duration;
import java.util.Properties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mail.MailSendException;
import org.springframework.mail.javamail.JavaMailSender;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
@DisplayName("Envoi des e-mails du compte par SMTP")
class SmtpAccountMailerTest {

    @Mock
    private JavaMailSender sender;

    private SmtpAccountMailer mailer;
    private MimeMessage message;

    @BeforeEach
    void setUp() {
        var properties = new AccountProperties("https://scope.test", "Scope <no-reply@scope.test>",
                Duration.ofHours(24), Duration.ofHours(1), Duration.ofMinutes(1), 5, Duration.ofMinutes(15));
        mailer = new SmtpAccountMailer(sender, properties);
        message = new MimeMessage(Session.getInstance(new Properties()));
        given(sender.createMimeMessage()).willReturn(message);
    }

    @Test
    @DisplayName("Envoie le lien de confirmation, en texte et en HTML, dans la langue demandée")
    void shouldSendVerificationEmail() throws Exception {
        // When
        mailer.sendEmailVerification("steven@example.com", "https://scope.test/#/verify-email?token=abc", "en");

        // Then
        verify(sender).send(message);
        message.saveChanges();
        assertThat(message.getSubject()).isEqualTo("Confirm your email address");
        assertThat(message.getFrom()[0].toString()).isEqualTo("Scope <no-reply@scope.test>");
        assertThat(message.getAllRecipients()[0].toString()).isEqualTo("steven@example.com");
        var raw = new java.io.ByteArrayOutputStream();
        message.writeTo(raw);
        assertThat(raw.toString(java.nio.charset.StandardCharsets.UTF_8))
                .contains("text/plain")
                .contains("text/html")
                .contains("https://scope.test/#/verify-email?token=abc");
    }

    @Test
    @DisplayName("Écrit en français par défaut")
    void shouldDefaultToFrench() throws Exception {
        // When
        mailer.sendPasswordReset("steven@example.com", "https://scope.test/#/reset-password?token=abc", "de");

        // Then
        assertThat(message.getSubject()).isEqualTo("Réinitialise ton mot de passe");
    }

    @Test
    @DisplayName("Signale un échec d'envoi par une erreur du domaine")
    void shouldWrapDeliveryFailure() {
        // Given
        willThrow(new MailSendException("SMTP indisponible")).given(sender).send(message);

        // When / Then
        assertThatThrownBy(() -> mailer.sendPasswordReset("steven@example.com", "https://scope.test/x", "fr"))
                .isInstanceOf(MailDeliveryException.class);
    }
}
