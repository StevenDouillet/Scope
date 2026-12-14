package com.scope.identity.internal.application;

import java.nio.charset.StandardCharsets;

/**
 * Règles d'un mot de passe acceptable (ADR 0010).
 *
 * <ul>
 *   <li>au moins {@value #MIN_LENGTH} caractères, sans compter les espaces autour ;</li>
 *   <li>au plus {@value #MAX_BYTES} octets en UTF-8 : BCrypt ignore tout ce qui dépasse,
 *       un mot de passe plus long serait donc trompeur.</li>
 * </ul>
 *
 * <p>Pas de règle de composition (majuscule, chiffre…) : la longueur protège mieux et
 * les gestionnaires de mots de passe sont encouragés.</p>
 */
public final class PasswordPolicy {

    /** Longueur minimale, en caractères. */
    public static final int MIN_LENGTH = 10;

    /** Taille maximale en octets UTF-8, limite de BCrypt. */
    public static final int MAX_BYTES = 72;

    private PasswordPolicy() {
    }

    /**
     * @param password mot de passe choisi
     * @throws WeakPasswordException s'il ne respecte pas la politique
     */
    public static void check(String password) {
        if (password == null
                || password.strip().codePointCount(0, password.strip().length()) < MIN_LENGTH
                || password.getBytes(StandardCharsets.UTF_8).length > MAX_BYTES) {
            throw new WeakPasswordException();
        }
    }
}
