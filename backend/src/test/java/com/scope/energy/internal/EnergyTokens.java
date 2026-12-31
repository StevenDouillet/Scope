package com.scope.energy.internal;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;

/** Faux jetons de Conso API, de même forme que les vrais. */
final class EnergyTokens {

    private EnergyTokens() {
    }

    static String token(String pointId, Instant expiresAt) {
        var claims = "{\"sub\":[\"%s\"],\"exp\":%d}".formatted(pointId, expiresAt.getEpochSecond());
        return "e30." + encode(claims) + ".c2ln";
    }

    static String encode(String json) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(json.getBytes(StandardCharsets.UTF_8));
    }
}
