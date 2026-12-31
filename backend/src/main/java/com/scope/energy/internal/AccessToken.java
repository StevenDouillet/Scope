package com.scope.energy.internal;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;
import java.util.regex.Pattern;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

/**
 * Jeton de Conso API, qui désigne lui-même le compteur et sa date d'expiration.
 *
 * <p>Sa signature n'est pas vérifiée ici : seul Conso API en a la clé, et il la contrôle à
 * chaque lecture. Son contenu ne sert qu'à savoir quel compteur demander.</p>
 *
 * @param pointId numéro du compteur (PRM), 14 chiffres
 * @param expiresAt fin de l'autorisation
 */
record AccessToken(String pointId, Instant expiresAt) {

    private static final JsonMapper JSON = JsonMapper.shared();
    private static final Pattern POINT_ID = Pattern.compile("\\d{14}");

    /**
     * @param token jeton collé par l'utilisateur
     * @throws EnergyException si ce n'est pas un jeton de Conso API
     */
    static AccessToken parse(String token) {
        var parts = token.split("\\.", -1);
        if (parts.length != 3) {
            throw new EnergyException(EnergyFailure.INVALID_TOKEN);
        }
        try {
            var claims = JSON.readTree(new String(Base64.getUrlDecoder().decode(parts[1]), StandardCharsets.UTF_8));
            var subject = claims.path("sub");
            var pointId = (subject.isArray() ? subject.path(0) : subject).asString("");
            var expiry = claims.path("exp").asLong(0);
            if (!POINT_ID.matcher(pointId).matches() || expiry <= 0) {
                throw new EnergyException(EnergyFailure.INVALID_TOKEN);
            }
            return new AccessToken(pointId, Instant.ofEpochSecond(expiry));
        } catch (JacksonException | IllegalArgumentException e) {
            throw new EnergyException(EnergyFailure.INVALID_TOKEN);
        }
    }
}
