import { afterEach, describe, expect, it } from 'vitest';
import garden from '@/styles/themes/_garden.scss?raw';
import midnight from '@/styles/themes/_midnight.scss?raw';
import { contrast, toHex } from './colors';
import { previewStyle, setTheme, theme } from './index';
import { emptyStyle, styleVariables, type ThemeStyle } from './style';

/** Couleurs hexadécimales opaques d'un thème. */
function colorsOf(source: string): Record<string, string> {
  return Object.fromEntries(
    [...source.matchAll(/--([\w-]+): (#[0-9a-f]+);/g)].flatMap(([, name = '', value = '']) => {
      const hex = value.length === 9 ? null : toHex(value);
      return hex ? [[name, hex]] : [];
    }),
  );
}

const SURFACES = ['color-background', 'sidebar-background', 'card-background', 'input-background'];
/** Couples texte / fond utilisés dans l'interface. */
const PAIRS: [string, string][] = [
  ...[
    'color-text-primary',
    'color-text-secondary',
    'color-text-muted',
    'color-primary',
    'color-primary-light',
    'color-danger-text',
    'color-warning',
  ].flatMap((text) => SURFACES.map((surface): [string, string] => [text, surface])),
  ...[1, 2, 3, 4, 5].flatMap((tint) =>
    [
      `tint-${String(tint)}-ink`,
      'color-text-primary',
      'color-text-muted',
      'color-danger-text',
      'color-warning',
    ].map((text): [string, string] => [text, `tint-${String(tint)}`]),
  ),
  ['color-text-primary', 'button-background'],
  ['color-text-primary', 'toast-background'],
  ['color-primary-ink', 'color-primary'],
  ['color-primary-light', 'sidebar-active-item-background'],
  ['color-primary-light', 'button-background'],
  ['color-primary-tag', 'color-primary-subtle'],
  ['tag-text-color', 'tag-background'],
  ['avatar-text-color', 'avatar-background'],
  ['color-info', 'color-info-subtle'],
  ['color-warning', 'color-warning-subtle'],
  ['color-success-text', 'color-success-subtle'],
  ['color-danger-text', 'color-danger-subtle'],
  ['color-rejected', 'color-rejected-subtle'],
  ['color-on-danger', 'color-danger'],
];

describe('thèmes', () => {
  afterEach(() => {
    setTheme('MIDNIGHT');
  });

  it('applique le thème à la page et le garde sur l’appareil', () => {
    setTheme('GARDEN');

    expect(theme.value).toBe('GARDEN');
    expect(document.documentElement.dataset.theme).toBe('garden');
    expect(localStorage.getItem('scope.theme')).toBe('GARDEN');
  });

  it('ignore un thème inconnu ou absent', () => {
    setTheme('NEON');
    setTheme(undefined);

    expect(theme.value).toBe('MIDNIGHT');
  });

  it('définit les mêmes variables dans chaque thème', () => {
    const names = (source: string) =>
      [...source.matchAll(/^ {2}--([\w-]+):/gm)].map(([, name]) => name).sort();

    expect(names(garden).length).toBeGreaterThan(50);
    expect(names(garden)).toEqual(names(midnight));
  });

  it('garde des textes lisibles dans le thème clair (contraste d’au moins 4,5)', () => {
    const colors = colorsOf(garden);
    const tooLow = PAIRS.map(([text, surface]) => ({
      pair: `${text} / ${surface}`,
      ratio: contrast(colors[text] ?? '#000000', colors[surface] ?? '#000000'),
    })).filter(({ ratio }) => ratio < 4.5);

    expect(tooLow).toEqual([]);
  });

  it('garde des textes lisibles quelles que soient les couleurs choisies', () => {
    const choices = ['#ffffff', '#000000', '#ff69b4', '#ffff00', '#2350b8', '#808080', '#b7f0c0'];
    const base = colorsOf(garden);

    for (const [index, color] of choices.entries()) {
      const other = choices[(index + 3) % choices.length] ?? color;
      const style: ThemeStyle = {
        ...emptyStyle(),
        colors: {
          PRIMARY: color,
          BACKGROUND: other,
          SIDEBAR: color,
          CARD: other,
          TEXT: color,
          TINT_1: color,
          TINT_2: other,
        },
      };
      const variables = Object.entries(styleVariables(style, base));
      const colors = { ...base, ...Object.fromEntries(variables.map(([k, v]) => [k.slice(2), v])) };
      const tooLow = PAIRS.filter(
        ([text, surface]) => contrast(colors[text] ?? '', colors[surface] ?? '') < 4.5,
      );

      expect(tooLow, color).toEqual([]);
    }
  });

  it('ne change que ce qui est retouché', () => {
    const base = colorsOf(garden);

    expect(styleVariables(emptyStyle(), base)).toEqual({});
    expect(styleVariables({ ...emptyStyle(), headingFont: 'LORA' }, base)).toEqual({
      '--font-family-heading': "'Lora Variable', Georgia, serif",
      '--heading-variation': "'wght' 600",
    });
    expect(styleVariables({ ...emptyStyle(), corners: 'SQUARE' }, base)['--radius-lg']).toBe('6px');
  });

  it('essaie des retouches sans les garder', () => {
    const root = document.documentElement.style;
    setTheme('GARDEN', { GARDEN: { ...emptyStyle(), corners: 'SQUARE' } });

    previewStyle({ ...emptyStyle(), corners: 'SOFT' });
    expect(root.getPropertyValue('--radius-lg')).toBe('12px');

    previewStyle(null);
    expect(root.getPropertyValue('--radius-lg')).toBe('6px');

    setTheme('MIDNIGHT');
    expect(root.getPropertyValue('--radius-lg')).toBe('');
    setTheme('MIDNIGHT', {});
  });
});
