package com.scope.identity.internal.security;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Paramètres des comptes par e-mail et mot de passe (préfixe {@code scope.accounts}, ADR 0010).
 *
 * @param publicUrl adresse publique du site ({@code APP_PUBLIC_URL}), base des liens envoyés
 *        par e-mail, sans barre finale (ex. {@code https://scope.example.com})
 * @param mailFrom expéditeur des e-mails ({@code MAIL_FROM}), ex. {@code Scope <no-reply@example.com>}
 * @param verificationLinkTtl durée de validité d'un lien de confirmation d'adresse
 * @param resetLinkTtl durée de validité d'un lien de réinitialisation du mot de passe
 * @param resendInterval délai minimal entre deux e-mails de même usage pour un compte
 * @param maxFailedLogins échecs de connexion consécutifs tolérés avant blocage
 * @param lockDuration durée du blocage de la connexion par mot de passe
 */
@ConfigurationProperties("scope.accounts")
public record AccountProperties(
        String publicUrl,
        String mailFrom,
        @DefaultValue("24h") Duration verificationLinkTtl,
        @DefaultValue("1h") Duration resetLinkTtl,
        @DefaultValue("1m") Duration resendInterval,
        @DefaultValue("5") int maxFailedLogins,
        @DefaultValue("15m") Duration lockDuration) {

    public AccountProperties {
        if (publicUrl == null || publicUrl.isBlank()) {
            throw new IllegalArgumentException("scope.accounts.public-url (APP_PUBLIC_URL) est obligatoire");
        }
        if (mailFrom == null || mailFrom.isBlank()) {
            throw new IllegalArgumentException("scope.accounts.mail-from (MAIL_FROM) est obligatoire");
        }
        publicUrl = publicUrl.strip().replaceAll("/+$", "");
        mailFrom = mailFrom.strip();
    }

    /**
     * @param route route de l'application, ex. {@code /reset-password}
     * @param token valeur du jeton, sûre dans une URL (Base64 URL)
     * @return lien complet vers cette route, le jeton en paramètre
     */
    public String link(String route, String token) {
        return publicUrl + "/#" + route + "?token=" + token;
    }
}
