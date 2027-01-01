import { ref, shallowRef } from 'vue';
import { BASE_VARIABLES, hexColors, styleVariables, type ThemeStyle } from './style';

/** Thèmes de l'interface, enregistrés sur l'utilisateur (`PUT /me/settings`). */
export type Theme = 'MIDNIGHT' | 'GARDEN';
export type ThemeStyles = Partial<Record<Theme, ThemeStyle>>;

export const THEMES: readonly Theme[] = ['MIDNIGHT', 'GARDEN'];

const THEME_KEY = 'scope.theme';
/** Variables CSS des retouches, déjà calculées. */
const VARIABLES_KEY = 'scope.theme-variables';

const isTheme = (value: unknown): value is Theme => THEMES.includes(value as Theme);

/** Valeur de `data-theme`, qui choisit les couleurs dans `src/styles/themes`. */
export const themeAttribute = (value: Theme): string => value.toLowerCase();

/** Dernier thème affiché sur cet appareil : évite un éclair de l'autre thème à l'ouverture. */
function storedTheme(): Theme {
  try {
    const stored = localStorage.getItem(THEME_KEY);
    return isTheme(stored) ? stored : 'MIDNIGHT';
  } catch {
    return 'MIDNIGHT';
  }
}

function storedVariables(): Record<string, string> {
  try {
    const stored: unknown = JSON.parse(localStorage.getItem(VARIABLES_KEY) ?? '{}');
    return Object.fromEntries(
      Object.entries(stored ?? {}).filter(
        (entry): entry is [string, string] =>
          entry[0].startsWith('--') && typeof entry[1] === 'string',
      ),
    );
  } catch {
    return {};
  }
}

function store(variables: Record<string, string>): void {
  try {
    localStorage.setItem(THEME_KEY, theme.value);
    localStorage.setItem(VARIABLES_KEY, JSON.stringify(variables));
  } catch {
    // Stockage refusé : le compte garde le choix.
  }
}

/** Thème affiché. Le compte fait foi : il remplace celui de l'appareil dès que le profil arrive. */
export const theme = ref<Theme>(storedTheme());
/** Retouches enregistrées sur le compte, par thème. */
export const themeStyles = shallowRef<ThemeStyles>({});
/** Retouches en cours d'essai dans l'éditeur, pas encore enregistrées. */
let preview: ThemeStyle | null = null;

const baseColors = new Map<Theme, Record<string, string>>();

/** Couleurs d'origine d'un thème, lues dans la feuille de style. */
export function originalColors(value: Theme): Record<string, string> {
  const known = baseColors.get(value);
  if (known) return known;
  const probe = document.createElement('div');
  probe.hidden = true;
  probe.dataset.theme = themeAttribute(value);
  document.body.append(probe);
  const styles = getComputedStyle(probe);
  const colors = hexColors(
    Object.fromEntries(BASE_VARIABLES.map((name) => [name, styles.getPropertyValue(`--${name}`)])),
  );
  probe.remove();
  baseColors.set(value, colors);
  return colors;
}

/** Variables CSS d'un thème retouché, à poser sur un élément qui porte son `data-theme`. */
export function customVariables(
  value: Theme,
  style: ThemeStyle | undefined,
): Record<string, string> {
  return style ? styleVariables(style, originalColors(value)) : {};
}

let applied: string[] = [];

function apply(variables: Record<string, string>): void {
  const root = document.documentElement;
  root.dataset.theme = themeAttribute(theme.value);
  applied.forEach((name) => root.style.removeProperty(name));
  Object.entries(variables).forEach(([name, value]) => {
    root.style.setProperty(name, value);
  });
  applied = Object.keys(variables);
  // Barre du navigateur mobile, de la couleur de l'en-tête.
  document
    .querySelector('meta[name="theme-color"]')
    ?.setAttribute('content', getComputedStyle(root).getPropertyValue('--color-background').trim());
}

/**
 * Affiche un thème et les retouches de l'utilisateur, sans les enregistrer sur le compte.
 *
 * @param next - Thème ; une valeur inconnue est ignorée.
 * @param styles - Retouches par thème ; absentes, celles déjà connues sont gardées.
 */
export function setTheme(next: string | null | undefined, styles?: ThemeStyles): void {
  if (!isTheme(next)) return;
  theme.value = next;
  if (styles) themeStyles.value = styles;
  const saved = customVariables(next, themeStyles.value[next]);
  apply(preview ? customVariables(next, preview) : saved);
  store(saved);
}

/** Essaie des retouches sur toute l'application ; `null` revient à celles du compte. */
export function previewStyle(style: ThemeStyle | null): void {
  preview = style;
  apply(customVariables(theme.value, style ?? themeStyles.value[theme.value]));
}

apply(storedVariables());
