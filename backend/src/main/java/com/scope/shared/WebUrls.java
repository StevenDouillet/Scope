package com.scope.shared;

import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Adresses web saisies par l'utilisateur (lien d'offre, raccourci).
 *
 * <p>Ces adresses finissent dans un {@code href} : seuls {@code http} et
 * {@code https} sont acceptés, pour qu'un lien {@code javascript://…} ne puisse
 * jamais être enregistré.</p>
 */
public final class WebUrls {

    private static final Pattern SCHEME = Pattern.compile("^([a-zA-Z][a-zA-Z\\d+.-]*)://");

    private WebUrls() {
    }

    /**
     * Indique si le texte peut être enregistré comme adresse web.
     *
     * @param input saisie brute ; vide accepté
     * @return faux si un schéma autre que http(s) est indiqué
     */
    public static boolean isAcceptable(String input) {
        var matcher = SCHEME.matcher(input.strip());
        if (!matcher.find()) {
            return true;
        }
        var scheme = matcher.group(1).toLowerCase(Locale.ROOT);
        return scheme.equals("http") || scheme.equals("https");
    }

    /**
     * Ajoute {@code https://} si aucun schéma n'est présent, comme l'application
     * existante. Une saisie vide reste vide.
     *
     * @param input saisie brute
     * @return adresse normalisée
     * @throws IllegalArgumentException si le schéma n'est pas http(s)
     */
    public static String normalize(String input) {
        var trimmed = input.strip();
        if (!isAcceptable(trimmed)) {
            throw new IllegalArgumentException("Seules les adresses http(s) sont acceptées");
        }
        if (trimmed.isEmpty() || SCHEME.matcher(trimmed).find()) {
            return trimmed;
        }
        return "https://" + trimmed;
    }
}
