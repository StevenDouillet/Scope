package com.scope.identity.internal.api;

import com.scope.identity.internal.application.TokenPair;
import com.scope.identity.internal.application.UserProfile;
import com.scope.identity.internal.domain.Theme;
import com.scope.identity.internal.domain.ThemeStyle;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/** Contrats JSON de l'authentification. */
final class AuthDtos {

    private AuthDtos() {
    }

    @Schema(description = "Connexion avec un ID token Google")
    record GoogleLoginRequest(
            @Schema(description = "ID token OpenID Connect obtenu auprès de Google")
            @NotBlank @Size(max = 8192) String idToken,
            @Schema(description = "Nonce généré par le client avant la redirection vers Google")
            @NotBlank @Size(max = 256) String nonce) {
    }

    @Schema(description = "Inscription avec un e-mail et un mot de passe")
    record RegisterRequest(
            @Schema(description = "Adresse e-mail, à confirmer par le lien reçu")
            @NotBlank @Email @Size(max = 320) String email,
            @Schema(description = "Mot de passe : au moins 10 caractères, 72 octets UTF-8 au plus")
            @NotBlank @Size(max = 200) String password,
            @Schema(description = "Langue de l'interface, aussi utilisée pour les e-mails", allowableValues = {"fr", "en"})
            @NotNull @Pattern(regexp = "fr|en") String language) {
    }

    @Schema(description = "Connexion avec un e-mail et un mot de passe")
    record PasswordLoginRequest(
            @NotBlank @Size(max = 320) String email,
            @NotBlank @Size(max = 200) String password) {
    }

    @Schema(description = "Adresse à qui envoyer un lien")
    record EmailRequest(@NotBlank @Email @Size(max = 320) String email) {
    }

    @Schema(description = "Jeton reçu dans un lien par e-mail")
    record EmailTokenRequest(@NotBlank @Size(max = 256) String token) {
    }

    @Schema(description = "Nouveau mot de passe choisi grâce au lien reçu par e-mail")
    record ResetPasswordRequest(
            @NotBlank @Size(max = 256) String token,
            @Schema(description = "Mot de passe : au moins 10 caractères, 72 octets UTF-8 au plus")
            @NotBlank @Size(max = 200) String password) {
    }

    @Schema(description = "Refresh token à échanger ou à révoquer")
    record RefreshTokenRequest(@NotBlank @Size(max = 256) String refreshToken) {
    }

    @Schema(description = "Moyens de connexion ouverts")
    record SignInOptionsResponse(
            @Schema(description = "Connexion Google possible") boolean google,
            @Schema(description = "Inscription et connexion par e-mail et mot de passe ouvertes") boolean password) {
    }

    @Schema(description = "Jetons délivrés par Scope")
    record TokenResponse(
            @Schema(description = "JWT à envoyer dans l'en-tête Authorization: Bearer") String accessToken,
            @Schema(description = "Toujours « Bearer »") String tokenType,
            @Schema(description = "Expiration du jeton d'accès (UTC)") Instant accessTokenExpiresAt,
            @Schema(description = "Jeton opaque à usage unique pour obtenir une nouvelle paire") String refreshToken,
            @Schema(description = "Expiration du refresh token (UTC)") Instant refreshTokenExpiresAt) {

        static TokenResponse from(TokenPair pair) {
            return new TokenResponse(pair.accessToken(), "Bearer", pair.accessTokenExpiresAt(),
                    pair.refreshToken(), pair.refreshTokenExpiresAt());
        }
    }

    @Schema(description = "Profil de l'utilisateur connecté")
    record MeResponse(
            UUID id,
            String email,
            @Schema(description = "Prénom fourni par Google, peut être absent") String firstName,
            @Schema(description = "Nom du message d'accueil choisi dans les réglages, peut être absent") String displayName,
            @Schema(description = "Langue de l'interface", allowableValues = {"fr", "en"}) String language,
            @Schema(description = "Thème de l'interface") Theme theme,
            @Schema(description = "Retouches de l'utilisateur, par thème") Map<Theme, ThemeStyle> themeStyles) {

        static MeResponse from(UserProfile profile) {
            return new MeResponse(profile.id(), profile.email(), profile.firstName(),
                    profile.displayName(), profile.language(), profile.theme(), profile.themeStyles());
        }
    }

    @Schema(description = "Réglages modifiables par l'utilisateur")
    record UpdateSettingsRequest(
            @Schema(description = "Nom du message d'accueil ; vide pour n'afficher que « Bonjour »")
            @Size(max = 100) String displayName,
            @Schema(description = "Langue de l'interface", allowableValues = {"fr", "en"})
            @NotNull @Pattern(regexp = "fr|en") String language,
            @Schema(description = "Thème de l'interface ; absent, il ne change pas", nullable = true) Theme theme) {
    }

    @Schema(description = "Retouches d'un thème ; ce qui est absent garde l'aspect d'origine")
    record CustomizeThemeRequest(
            @Schema(description = "Couleurs choisies, au format #rrggbb")
            Map<ThemeStyle.Color, @NotNull @Pattern(regexp = "#[0-9a-f]{6}") String> colors,
            @Schema(description = "Police des titres", nullable = true) ThemeStyle.Font headingFont,
            @Schema(description = "Police du texte", nullable = true) ThemeStyle.Font bodyFont,
            @Schema(description = "Forme des angles", nullable = true) ThemeStyle.Corners corners) {

        ThemeStyle toStyle() {
            return new ThemeStyle(colors, headingFont, bodyFont, corners);
        }
    }
}
