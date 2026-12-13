/**
 * Éléments réellement transverses, utilisables par tous les modules.
 *
 * <p>Ce module reste volontairement minimal : horloge applicative et traduction
 * des erreurs au format {@code ProblemDetail} (RFC 9457). Aucune logique métier
 * ne doit y être ajoutée.</p>
 */
@ApplicationModule(displayName = "Shared", type = ApplicationModule.Type.OPEN)
package com.scope.shared;

import org.springframework.modulith.ApplicationModule;
