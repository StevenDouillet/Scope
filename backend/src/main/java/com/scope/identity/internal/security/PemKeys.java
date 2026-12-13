package com.scope.identity.internal.security;

import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;

/**
 * Lecture des clés RSA fournies en PEM par les variables d'environnement.
 *
 * <p>Formats attendus : {@code -----BEGIN PRIVATE KEY-----} (PKCS#8) et
 * {@code -----BEGIN PUBLIC KEY-----} (X.509), tels que produits par
 * {@code infrastructure/scripts/generate-jwt-keys.sh}.</p>
 */
final class PemKeys {

    private PemKeys() {
    }

    /**
     * @param pem clé privée PKCS#8, avec ou sans en-têtes, retours à la ligne réels ou {@code \n}
     * @return clé privée RSA
     * @throws IllegalStateException si la clé est illisible
     */
    static RSAPrivateKey privateKey(String pem) {
        try {
            var spec = new PKCS8EncodedKeySpec(decode(pem));
            return (RSAPrivateKey) KeyFactory.getInstance("RSA").generatePrivate(spec);
        } catch (GeneralSecurityException | IllegalArgumentException | ClassCastException ex) {
            throw new IllegalStateException("JWT_PRIVATE_KEY illisible (PEM PKCS#8 RSA attendu)", ex);
        }
    }

    /**
     * @param pem clé publique X.509, avec ou sans en-têtes
     * @return clé publique RSA
     * @throws IllegalStateException si la clé est illisible
     */
    static RSAPublicKey publicKey(String pem) {
        try {
            var spec = new X509EncodedKeySpec(decode(pem));
            return (RSAPublicKey) KeyFactory.getInstance("RSA").generatePublic(spec);
        } catch (GeneralSecurityException | IllegalArgumentException | ClassCastException ex) {
            throw new IllegalStateException("JWT_PUBLIC_KEY illisible (PEM X.509 RSA attendu)", ex);
        }
    }

    /** @return nouvelle paire RSA 2048 bits, pour le développement local */
    static KeyPair generate() {
        try {
            var generator = KeyPairGenerator.getInstance("RSA");
            generator.initialize(2048);
            return generator.generateKeyPair();
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException("Génération de la paire RSA impossible", ex);
        }
    }

    private static byte[] decode(String pem) {
        var base64 = pem.replace("\\n", "\n")
                .replaceAll("-----(BEGIN|END) [A-Z ]+-----", "")
                .replaceAll("\\s", "");
        return Base64.getDecoder().decode(base64);
    }
}
