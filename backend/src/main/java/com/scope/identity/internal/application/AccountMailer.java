package com.scope.identity.internal.application;

/**
 * Envoi des e-mails liés au compte (ADR 0010). L'envoi est synchrone : un échec
 * remonte à l'appelant, qui annule l'opération.
 *
 * <p>Chaque méthode reçoit la langue du destinataire ({@code fr} ou {@code en}).</p>
 */
public interface AccountMailer {

    /**
     * @param to adresse du destinataire
     * @param link lien de confirmation de l'adresse
     * @param language langue de l'e-mail
     */
    void sendEmailVerification(String to, String link, String language);

    /**
     * Prévient qu'une inscription a été tentée avec une adresse qui a déjà un compte,
     * sans révéler cette information à l'auteur de la tentative.
     *
     * @param to adresse du destinataire
     * @param signInLink lien vers la page de connexion
     * @param resetLink lien de choix d'un nouveau mot de passe, à usage unique
     * @param language langue de l'e-mail
     */
    void sendAccountAlreadyExists(String to, String signInLink, String resetLink, String language);

    /**
     * @param to adresse du destinataire
     * @param link lien de choix d'un nouveau mot de passe
     * @param language langue de l'e-mail
     */
    void sendPasswordReset(String to, String link, String language);
}
