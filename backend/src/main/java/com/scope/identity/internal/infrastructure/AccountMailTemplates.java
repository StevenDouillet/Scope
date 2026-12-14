package com.scope.identity.internal.infrastructure;

import java.util.Map;
import org.springframework.web.util.HtmlUtils;

/**
 * Textes des e-mails liés au compte, en français et en anglais (ADR 0009 et 0010).
 *
 * <p>Chaque e-mail existe en texte brut et en HTML simple (styles en ligne, un seul
 * bouton), pour s'afficher correctement dans tous les clients de messagerie.</p>
 */
final class AccountMailTemplates {

    /** Contenu prêt à envoyer. */
    record Mail(String subject, String text, String html) {
    }

    private record Copy(String subject, String intro, String action, String outro) {
    }

    private static final Map<String, Copy> VERIFICATION = Map.of(
            "fr", new Copy(
                    "Confirme ton adresse e-mail",
                    "Bienvenue sur Scope ! Confirme ton adresse pour activer ton compte.",
                    "Confirmer mon adresse",
                    "Ce lien est valable 24 heures. Si tu n'as pas créé de compte, ignore cet e-mail."),
            "en", new Copy(
                    "Confirm your email address",
                    "Welcome to Scope! Confirm your address to activate your account.",
                    "Confirm my address",
                    "This link is valid for 24 hours. If you didn't create an account, ignore this email."));

    private static final Map<String, Copy> RESET = Map.of(
            "fr", new Copy(
                    "Réinitialise ton mot de passe",
                    "Tu as demandé à changer ton mot de passe Scope.",
                    "Choisir un nouveau mot de passe",
                    "Ce lien est valable 1 heure. Si tu n'as rien demandé, ignore cet e-mail : ton mot de passe reste le même."),
            "en", new Copy(
                    "Reset your password",
                    "You asked to change your Scope password.",
                    "Choose a new password",
                    "This link is valid for 1 hour. If you didn't ask for it, ignore this email: your password stays the same."));

    private static final Map<String, Copy> ALREADY_EXISTS = Map.of(
            "fr", new Copy(
                    "Tu as déjà un compte Scope",
                    "Quelqu'un a essayé de créer un compte Scope avec cette adresse, mais elle en a déjà un. "
                            + "Si c'était toi, connecte-toi (avec Google si c'est ainsi que tu as créé ton compte) "
                            + "ou choisis un nouveau mot de passe.",
                    "Choisir un nouveau mot de passe",
                    "Ce lien est valable 1 heure. Si ce n'était pas toi, ignore cet e-mail."),
            "en", new Copy(
                    "You already have a Scope account",
                    "Someone tried to create a Scope account with this address, but it already has one. "
                            + "If it was you, sign in (with Google if that's how you created your account) "
                            + "or choose a new password.",
                    "Choose a new password",
                    "This link is valid for 1 hour. If it wasn't you, ignore this email."));

    private static final Map<String, String> SIGN_IN = Map.of("fr", "Se connecter", "en", "Sign in");

    private AccountMailTemplates() {
    }

    static Mail emailVerification(String link, String language) {
        return render(copy(VERIFICATION, language), link, null, language);
    }

    static Mail passwordReset(String link, String language) {
        return render(copy(RESET, language), link, null, language);
    }

    static Mail accountAlreadyExists(String signInLink, String resetLink, String language) {
        return render(copy(ALREADY_EXISTS, language), resetLink, signInLink, language);
    }

    private static Copy copy(Map<String, Copy> copies, String language) {
        return copies.getOrDefault(language, copies.get("fr"));
    }

    private static Mail render(Copy copy, String link, String signInLink, String language) {
        var signInLabel = SIGN_IN.getOrDefault(language, SIGN_IN.get("fr"));
        var text = new StringBuilder()
                .append(copy.intro()).append("\n\n")
                .append(copy.action()).append(" : ").append(link).append("\n\n");
        if (signInLink != null) {
            text.append(signInLabel).append(" : ").append(signInLink).append("\n\n");
        }
        text.append(copy.outro()).append("\n\n— Scope\n");

        var secondary = signInLink == null ? "" : """
                <p style="margin:0 0 24px"><a href="%s" style="color:#8b6ef0">%s</a></p>"""
                .formatted(HtmlUtils.htmlEscape(signInLink), HtmlUtils.htmlEscape(signInLabel));
        var html = """
                <!DOCTYPE html>
                <html lang="%s"><body style="margin:0;padding:32px 16px;background:#0f1218;font-family:-apple-system,\
                BlinkMacSystemFont,'Segoe UI',Roboto,sans-serif;color:#e6e9ef">
                <div style="max-width:480px;margin:0 auto;padding:32px;background:#171b23;border:1px solid #2b394c;\
                border-radius:16px">
                <p style="margin:0 0 24px;font-size:20px;font-weight:700;color:#ffffff">Scope</p>
                <p style="margin:0 0 24px;line-height:1.5">%s</p>
                <p style="margin:0 0 24px"><a href="%s" style="display:inline-block;padding:12px 20px;\
                background:#8b6ef0;color:#ffffff;text-decoration:none;border-radius:10px;font-weight:600">%s</a></p>
                %s<p style="margin:0;font-size:13px;line-height:1.5;color:#8a94a6">%s</p>
                </div></body></html>"""
                .formatted(HtmlUtils.htmlEscape(language), HtmlUtils.htmlEscape(copy.intro()),
                        HtmlUtils.htmlEscape(link), HtmlUtils.htmlEscape(copy.action()), secondary,
                        HtmlUtils.htmlEscape(copy.outro()));
        return new Mail(copy.subject(), text.toString(), html);
    }
}
