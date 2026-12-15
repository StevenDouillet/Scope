package com.scope.identity.internal.application;

import com.scope.identity.internal.domain.SignInSettings;
import com.scope.identity.internal.infrastructure.SignInSettingsRepository;
import com.scope.identity.internal.security.AuthProperties;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Moyens de connexion ouverts.
 *
 * <p>La connexion Google dépend de la configuration ({@code GOOGLE_CLIENT_IDS}). Les
 * comptes par e-mail et mot de passe dépendent d'un réglage en base
 * ({@code sign_in_settings}), relu à chaque appel : un changement par SQL s'applique
 * aussitôt, sans redémarrage. Sans ligne de réglage, ils sont considérés fermés.</p>
 */
@Service
public class SignInOptions {

    private final SignInSettingsRepository settings;
    private final AuthProperties authProperties;

    public SignInOptions(SignInSettingsRepository settings, AuthProperties authProperties) {
        this.settings = settings;
        this.authProperties = authProperties;
    }

    /** @return vrai si au moins un client ID Google est configuré */
    public boolean isGoogleEnabled() {
        return !authProperties.googleClientIds().isEmpty();
    }

    /** @return vrai si l'inscription et la connexion par mot de passe sont ouvertes */
    @Transactional(readOnly = true)
    public boolean isPasswordAccountsEnabled() {
        return settings.findById(SignInSettings.SINGLETON_ID)
                .map(SignInSettings::isPasswordAccountsEnabled)
                .orElse(false);
    }

    /**
     * Refuse l'opération si les comptes par e-mail sont fermés.
     *
     * @throws PasswordAccountsDisabledException si le réglage les désactive
     */
    public void requirePasswordAccounts() {
        if (!isPasswordAccountsEnabled()) {
            throw new PasswordAccountsDisabledException();
        }
    }
}
