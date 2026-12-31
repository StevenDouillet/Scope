package com.scope.calendar.internal;

import java.net.Inet6Address;
import java.net.InetAddress;
import java.net.URI;
import java.net.UnknownHostException;
import java.util.stream.Stream;
import org.springframework.stereotype.Component;

/**
 * Adresses que le serveur accepte d'appeler pour un utilisateur.
 *
 * <p>Le lien est choisi par l'utilisateur : sans ce contrôle, il pourrait faire interroger le
 * réseau interne du serveur (SSRF). Seuls les hôtes publics, en HTTPS sur le port 443, passent.
 * Le certificat vérifié ensuite empêche aussi un nom de changer d'adresse entre-temps.</p>
 */
@Component
class FeedAddressPolicy {

    private static final int HTTPS_PORT = 443;

    /**
     * @param uri adresse à appeler, redirection comprise
     * @throws FeedException si l'adresse n'est pas acceptée ou si son hôte n'existe pas
     */
    void check(URI uri) {
        var host = uri.getHost();
        if (!"https".equalsIgnoreCase(uri.getScheme()) || host == null || uri.getUserInfo() != null
                || (uri.getPort() != -1 && uri.getPort() != HTTPS_PORT)) {
            throw new FeedException(FeedFailure.INVALID_LINK);
        }
        try {
            if (!Stream.of(InetAddress.getAllByName(host)).allMatch(FeedAddressPolicy::isPublic)) {
                throw new FeedException(FeedFailure.INVALID_LINK);
            }
        } catch (UnknownHostException e) {
            throw new FeedException(FeedFailure.UNREACHABLE);
        }
    }

    /** Vrai si l'adresse n'est ni locale, ni privée, ni réservée. */
    static boolean isPublic(InetAddress address) {
        if (address.isAnyLocalAddress() || address.isLoopbackAddress() || address.isLinkLocalAddress()
                || address.isSiteLocalAddress() || address.isMulticastAddress()) {
            return false;
        }
        var bytes = address.getAddress();
        int first = bytes[0] & 0xff;
        int second = bytes[1] & 0xff;
        if (address instanceof Inet6Address) {
            return (first & 0xe0) == 0x20 && !(first == 0x20 && second == 0x02); // 2000::/3, sans 6to4
        }
        var sharedByCarrier = first == 100 && (second & 0xc0) == 64; // 100.64.0.0/10
        return first != 0 && first < 240 && !sharedByCarrier;
    }
}
