package com.scope.calendar.internal;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.regex.Pattern;

/** Liens de calendrier collés par l'utilisateur. */
final class FeedLinks {

    private static final Pattern KNOWN_SCHEME = Pattern.compile("^(webcals?|https?)://", Pattern.CASE_INSENSITIVE);

    private FeedLinks() {
    }

    /**
     * Ramène un lien à son adresse HTTPS : {@code webcal://} (iCloud) n'est qu'un autre nom de HTTP.
     *
     * @param link lien collé
     * @return adresse en {@code https://}
     * @throws FeedException si ce n'est pas une adresse valide
     */
    static URI parse(String link) {
        try {
            return new URI("https://" + KNOWN_SCHEME.matcher(link.strip()).replaceFirst(""));
        } catch (URISyntaxException e) {
            throw new FeedException(FeedFailure.INVALID_LINK);
        }
    }
}
