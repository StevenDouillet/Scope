package com.scope.identity.internal.domain;

import java.util.Map;

/**
 * Retouches d'un utilisateur sur un thème. Ce qui est absent garde l'aspect d'origine.
 *
 * @param colors couleurs choisies, au format {@code #rrggbb}
 * @param headingFont police des titres, éventuellement {@code null}
 * @param bodyFont police du texte, éventuellement {@code null}
 * @param corners forme des angles, éventuellement {@code null}
 */
public record ThemeStyle(Map<Color, String> colors, Font headingFont, Font bodyFont, Corners corners) {

    public ThemeStyle {
        colors = colors == null ? Map.of() : Map.copyOf(colors);
    }

    /** @return vrai si aucune retouche n'est faite */
    boolean unchanged() {
        return colors.isEmpty() && headingFont == null && bodyFont == null && corners == null;
    }

    /** Couleurs modifiables ; l'interface en déduit les autres (bordures, survols, textes). */
    public enum Color {
        /** Boutons, liens et sélection. */
        PRIMARY,
        BACKGROUND,
        SIDEBAR,
        CARD,
        TEXT,
        CHART,
        /** Fonds des indicateurs, colonnes et pastilles, donnés à tour de rôle. */
        TINT_1,
        TINT_2,
        TINT_3,
        TINT_4,
        TINT_5
    }

    /** Polices proposées. */
    public enum Font {
        /** Police de l'appareil. */
        SYSTEM,
        NUNITO,
        FREDOKA,
        QUICKSAND,
        LORA,
        SPACE_GROTESK,
        CAVEAT
    }

    /** Forme des angles des cartes, champs et boutons. */
    public enum Corners {
        SQUARE,
        SOFT,
        ROUND
    }
}
