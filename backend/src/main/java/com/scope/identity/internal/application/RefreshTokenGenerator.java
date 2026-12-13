package com.scope.identity.internal.application;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;
import org.springframework.stereotype.Component;

/**
 * Génère les valeurs de refresh token et calcule leur hachage de stockage.
 *
 * <p>Une valeur contient 256 bits aléatoires (encodés en Base64 URL). Comme elle
 * est imprévisible, un simple SHA-256 suffit pour le stockage : pas besoin d'un
 * hachage lent de type mot de passe.</p>
 */
@Component
public class RefreshTokenGenerator {

    private final SecureRandom random = new SecureRandom();

    /** @return nouvelle valeur opaque à remettre au client */
    public String newToken() {
        var bytes = new byte[32];
        random.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    /**
     * @param token valeur remise au client
     * @return SHA-256 en hexadécimal (64 caractères), seule forme stockée en base
     */
    public String hash(String token) {
        try {
            var digest = MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 indisponible", ex);
        }
    }
}
