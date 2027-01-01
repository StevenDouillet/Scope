/** Calculs sur des couleurs `#rrggbb`. */

function channels(hex: string): [number, number, number] {
  const value = parseInt(hex.slice(1), 16);
  return [(value >> 16) & 255, (value >> 8) & 255, value & 255];
}

/** Ramène `#rgb` et `#rrggbbaa` à `#rrggbb` ; `null` si ce n'est pas une couleur hexadécimale. */
export function toHex(value: string): string | null {
  const hex = value.trim().toLowerCase();
  if (/^#[0-9a-f]{3}$/.test(hex)) return hex.replace(/[0-9a-f]/g, '$&$&');
  return /^#[0-9a-f]{6}([0-9a-f]{2})?$/.test(hex) ? hex.slice(0, 7) : null;
}

/** Mélange deux couleurs : `amount` est la part de la seconde (0 à 1). */
export function mix(from: string, to: string, amount: number): string {
  const target = channels(to);
  const mixed = channels(from).map((channel, index) =>
    Math.round(channel + ((target[index] ?? 0) - channel) * amount)
      .toString(16)
      .padStart(2, '0'),
  );
  return `#${mixed.join('')}`;
}

/** Luminance relative (WCAG), de 0 (noir) à 1 (blanc). */
export function luminance(hex: string): number {
  const [r, g, b] = channels(hex).map((value) => {
    const channel = value / 255;
    return channel <= 0.04045 ? channel / 12.92 : ((channel + 0.055) / 1.055) ** 2.4;
  }) as [number, number, number];
  return 0.2126 * r + 0.7152 * g + 0.0722 * b;
}

/** Contraste entre deux couleurs (WCAG), de 1 à 21. */
export function contrast(a: string, b: string): number {
  const [x, y] = [luminance(a), luminance(b)];
  return (Math.max(x, y) + 0.05) / (Math.min(x, y) + 0.05);
}

/** Rapproche `color` de `end` par petits pas, jusqu'à ce qu'elle convienne. */
export function adjustUntil(
  color: string,
  end: string,
  accept: (color: string) => boolean,
): string {
  for (let step = 0; step < 50; step += 1) {
    const candidate = mix(color, end, step / 50);
    if (accept(candidate)) return candidate;
  }
  return end;
}
