import { adjustUntil, contrast, luminance, mix, toHex } from './colors';

/** Couleurs modifiables ; les autres (bordures, survols, textes) en sont déduites. */
export const MAIN_COLORS = ['PRIMARY', 'BACKGROUND', 'SIDEBAR', 'CARD', 'TEXT', 'CHART'] as const;
/** Pastels des indicateurs, colonnes et pastilles, donnés à tour de rôle. */
export const TINT_COLORS = ['TINT_1', 'TINT_2', 'TINT_3', 'TINT_4', 'TINT_5'] as const;
export type ThemeColor = (typeof MAIN_COLORS)[number] | (typeof TINT_COLORS)[number];

export const CORNERS = ['SQUARE', 'SOFT', 'ROUND'] as const;
export type Corners = (typeof CORNERS)[number];

interface FontChoice {
  /** Nom affiché ; absent pour la police de l'appareil, dont le nom est traduit. */
  name?: string;
  family: string;
  /** Réglage d'épaisseur des titres. */
  heading: string;
  /** Lisible en petite taille : proposée aussi pour le texte. */
  body: boolean;
}

const SYSTEM_FAMILY = "system-ui, -apple-system, 'Segoe UI', Roboto, sans-serif";

/** Polices proposées, livrées avec l'application (`src/styles/base/_fonts.scss`). */
export const FONTS = {
  SYSTEM: { family: SYSTEM_FAMILY, heading: 'normal', body: true },
  NUNITO: {
    name: 'Nunito',
    family: `'Nunito Variable', ${SYSTEM_FAMILY}`,
    heading: 'normal',
    body: true,
  },
  FREDOKA: {
    name: 'Fredoka',
    family: `'Fredoka Variable', ${SYSTEM_FAMILY}`,
    heading: "'wght' 500",
    body: true,
  },
  QUICKSAND: {
    name: 'Quicksand',
    family: `'Quicksand Variable', ${SYSTEM_FAMILY}`,
    heading: 'normal',
    body: true,
  },
  LORA: {
    name: 'Lora',
    family: "'Lora Variable', Georgia, serif",
    heading: "'wght' 600",
    body: true,
  },
  SPACE_GROTESK: {
    name: 'Space Grotesk',
    family: `'Space Grotesk Variable', ${SYSTEM_FAMILY}`,
    heading: 'normal',
    body: true,
  },
  CAVEAT: { name: 'Caveat', family: "'Caveat Variable', cursive", heading: 'normal', body: false },
} as const satisfies Record<string, FontChoice>;
export type Font = keyof typeof FONTS;

/** Retouches de l'utilisateur sur un thème ; ce qui est absent garde l'aspect d'origine. */
export interface ThemeStyle {
  colors: Partial<Record<ThemeColor, string>>;
  headingFont: Font | null;
  bodyFont: Font | null;
  corners: Corners | null;
}

export const emptyStyle = (): ThemeStyle => ({
  colors: {},
  headingFont: null,
  bodyFont: null,
  corners: null,
});

/** Variable CSS (sans `--`) derrière chaque couleur modifiable. */
export const COLOR_VARIABLES: Record<ThemeColor, string> = {
  PRIMARY: 'color-primary',
  BACKGROUND: 'color-background',
  SIDEBAR: 'sidebar-background',
  CARD: 'card-background',
  TEXT: 'color-text-primary',
  CHART: 'chart-bar',
  TINT_1: 'tint-1',
  TINT_2: 'tint-2',
  TINT_3: 'tint-3',
  TINT_4: 'tint-4',
  TINT_5: 'tint-5',
};

const RADII: Record<Corners, Record<string, number>> = {
  SQUARE: { xs: 2, field: 3, sm: 3, md: 4, column: 4, lg: 6, xl: 8 },
  SOFT: { xs: 5, field: 7, sm: 8, md: 9, column: 10, lg: 12, xl: 14 },
  ROUND: { xs: 8, field: 12, sm: 12, md: 14, column: 16, lg: 20, xl: 24 },
};

/** Contraste minimal d'un texte sur son fond (WCAG AA). */
const READABLE = 4.5;
/** Textes d'origine que les fonds choisis doivent laisser lisibles. */
const FIXED_TEXTS = ['color-text-muted', 'color-warning', 'color-danger-text'];

/** Couleurs du thème d'origine lues pour en déduire les autres. */
export const BASE_VARIABLES = [
  ...Object.values(COLOR_VARIABLES),
  ...FIXED_TEXTS,
  'color-text-secondary',
  'color-primary-light',
  'input-background',
  'button-background',
  'sidebar-active-item-background',
];

/**
 * Variables CSS à poser par-dessus un thème pour appliquer des retouches.
 *
 * Les textes restent toujours lisibles : un thème clair garde des fonds clairs, un thème
 * sombre des fonds sombres, et une teinte trop proche de son fond est foncée ou éclaircie
 * juste ce qu'il faut.
 *
 * @param style - Retouches de l'utilisateur.
 * @param base - Couleurs d'origine du thème, `#rrggbb`, par variable ({@link BASE_VARIABLES}).
 */
export function styleVariables(
  style: ThemeStyle,
  base: Readonly<Record<string, string>>,
): Record<string, string> {
  const changed: Record<string, string> = {};
  const { colors } = style;
  const get = (name: string): string => changed[name] ?? base[name] ?? '#808080';

  const isLight = luminance(get('color-background')) > 0.4;
  /** Vers où vont les fonds quand il faut plus de contraste, et vers où vont les textes. */
  const paper = isLight ? '#ffffff' : '#000000';
  const ink = isLight ? '#000000' : '#ffffff';

  const readableOn = (color: string, surfaces: readonly string[]): string =>
    adjustUntil(color, ink, (candidate) =>
      surfaces.every((surface) => contrast(candidate, surface) >= READABLE),
    );
  const fixedTexts = FIXED_TEXTS.map(get);
  const asSurface = (color: string): string =>
    adjustUntil(color, paper, (candidate) =>
      fixedTexts.every((text) => contrast(text, candidate) >= READABLE),
    );

  if (colors.BACKGROUND) changed['color-background'] = asSurface(colors.BACKGROUND);
  if (colors.SIDEBAR) {
    const sidebar = asSurface(colors.SIDEBAR);
    changed['sidebar-background'] = sidebar;
    // L'heure du téléphone est écrite en blanc dessus.
    changed['status-bar-background'] = adjustUntil(
      sidebar,
      '#000000',
      (candidate) => contrast('#ffffff', candidate) >= READABLE,
    );
  }
  if (colors.CARD) {
    const card = asSurface(colors.CARD);
    changed['card-background'] = card;
    changed['input-background'] = asSurface(mix(card, ink, 0.02));
    changed['button-background'] = asSurface(mix(card, ink, 0.05));
    changed['color-surface-raised'] = asSurface(mix(card, ink, 0.03));
    changed['photo-scrim'] = `${card}e0`;
    changed['login-card-background'] = `${card}d9`;
    changed['skeleton-background'] = mix(card, ink, 0.07);
    changed['skeleton-highlight'] = mix(card, ink, 0.03);
  }
  const surfacesChanged = Boolean(colors.BACKGROUND ?? colors.SIDEBAR ?? colors.CARD);
  if (colors.BACKGROUND ?? colors.CARD) {
    const card = get('card-background');
    changed['color-border'] = mix(card, ink, 0.12);
    changed['color-border-strong'] = mix(card, ink, 0.18);
    changed['color-border-stronger'] = mix(card, ink, 0.28);
  }

  TINT_COLORS.forEach((name) => {
    const color = colors[name];
    if (!color) return;
    const tint = asSurface(color);
    changed[COLOR_VARIABLES[name]] = tint;
    changed[`${COLOR_VARIABLES[name]}-ink`] = readableOn(mix(tint, ink, 0.5), [tint]);
  });

  const surfaces = [
    'color-background',
    'sidebar-background',
    'card-background',
    'input-background',
    'button-background',
  ].map(get);

  if (colors.TEXT) {
    const tints = TINT_COLORS.map((name) => COLOR_VARIABLES[name]).flatMap(
      (name) => changed[name] ?? base[name] ?? [],
    );
    const text = readableOn(colors.TEXT, [...surfaces, ...tints]);
    const fainter = (amount: number) =>
      readableOn(mix(text, get('card-background'), amount), [...surfaces, ...tints]);
    changed['color-text-primary'] = text;
    changed['color-text-secondary'] = fainter(0.18);
    changed['color-text-muted'] = fainter(0.3);
  }

  if (colors.PRIMARY ?? surfacesChanged) {
    const primary = readableOn(colors.PRIMARY ?? get('color-primary'), surfaces);
    changed['color-primary'] = primary;
    changed['color-primary-ink'] = contrast('#ffffff', primary) >= READABLE ? '#ffffff' : '#17121f';
    changed['color-primary-light'] = readableOn(
      colors.PRIMARY ? mix(primary, ink, isLight ? 0.12 : 0.3) : get('color-primary-light'),
      [...surfaces, get('sidebar-active-item-background')],
    );
  }
  if (colors.PRIMARY) {
    const primary = get('color-primary');
    const card = get('card-background');
    const subtle = mix(card, primary, isLight ? 0.16 : 0.22);
    changed['color-primary-subtle'] = subtle;
    changed['color-primary-tag'] = readableOn(get('color-primary-light'), [subtle]);
    changed['color-primary-border'] = mix(card, primary, 0.42);
    changed['toast-background'] = adjustUntil(
      mix(card, primary, 0.18),
      paper,
      (candidate) => contrast(get('color-text-primary'), candidate) >= READABLE,
    );
    changed['login-glow-primary'] = isLight ? mix(primary, paper, 0.5) : primary;
    changed['login-wave'] = primary;
  }
  if (colors.CHART) changed['chart-bar'] = colors.CHART;

  if (style.bodyFont) changed['font-family'] = FONTS[style.bodyFont].family;
  if (style.headingFont) {
    changed['font-family-heading'] = FONTS[style.headingFont].family;
    changed['heading-variation'] = FONTS[style.headingFont].heading;
  }
  if (style.corners) {
    for (const [name, size] of Object.entries(RADII[style.corners])) {
      changed[`radius-${name}`] = `${String(size)}px`;
    }
  }
  return Object.fromEntries(Object.entries(changed).map(([name, value]) => [`--${name}`, value]));
}

/** Garde les seules couleurs hexadécimales d'un ensemble de valeurs CSS. */
export function hexColors(values: Record<string, string>): Record<string, string> {
  return Object.fromEntries(
    Object.entries(values).flatMap(([name, value]) => {
      const hex = toHex(value);
      return hex ? [[name, hex]] : [];
    }),
  );
}
