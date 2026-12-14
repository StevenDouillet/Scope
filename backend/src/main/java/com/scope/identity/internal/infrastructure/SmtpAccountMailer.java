package com.scope.identity.internal.infrastructure;

import com.scope.identity.internal.application.AccountMailer;
import com.scope.identity.internal.application.MailDeliveryException;
import com.scope.identity.internal.security.AccountProperties;
import jakarta.mail.MessagingException;
import java.nio.charset.StandardCharsets;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Component;

/**
 * Envoie les e-mails du compte par SMTP ({@code SMTP_*}, ADR 0010), de façon synchrone :
 * pas de file d'attente ni de tâche de fond (AGENTS.md).
 *
 * <p>En local, le serveur SMTP est Mailpit (docker-compose), qui garde les e-mails sans
 * les distribuer et les affiche sur {@code http://localhost:8025}.</p>
 */
@Component
class SmtpAccountMailer implements AccountMailer {

    private final JavaMailSender sender;
    private final AccountProperties properties;

    SmtpAccountMailer(JavaMailSender sender, AccountProperties properties) {
        this.sender = sender;
        this.properties = properties;
    }

    @Override
    public void sendEmailVerification(String to, String link, String language) {
        send(to, AccountMailTemplates.emailVerification(link, language));
    }

    @Override
    public void sendAccountAlreadyExists(String to, String signInLink, String resetLink, String language) {
        send(to, AccountMailTemplates.accountAlreadyExists(signInLink, resetLink, language));
    }

    @Override
    public void sendPasswordReset(String to, String link, String language) {
        send(to, AccountMailTemplates.passwordReset(link, language));
    }

    private void send(String to, AccountMailTemplates.Mail mail) {
        try {
            var message = sender.createMimeMessage();
            var helper = new MimeMessageHelper(message, true, StandardCharsets.UTF_8.name());
            helper.setFrom(properties.mailFrom());
            helper.setTo(to);
            helper.setSubject(mail.subject());
            helper.setText(mail.text(), mail.html());
            sender.send(message);
        } catch (MailException | MessagingException ex) {
            throw new MailDeliveryException(ex);
        }
    }
}
