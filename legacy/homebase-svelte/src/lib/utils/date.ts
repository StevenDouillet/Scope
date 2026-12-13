const DAYS = ['dimanche', 'lundi', 'mardi', 'mercredi', 'jeudi', 'vendredi', 'samedi'] as const;

export const capitalize = (s: string): string => s.charAt(0).toUpperCase() + s.slice(1);

export const pad2 = (n: number): string => String(n).padStart(2, '0');

export const dayName = (d: Date): string => DAYS[d.getDay()] ?? '';

/** Numéro de semaine ISO 8601. */
export function isoWeek(d: Date): number {
  const t = new Date(Date.UTC(d.getFullYear(), d.getMonth(), d.getDate()));
  const day = t.getUTCDay() || 7;
  t.setUTCDate(t.getUTCDate() + 4 - day);
  const yearStart = new Date(Date.UTC(t.getUTCFullYear(), 0, 1));
  return Math.ceil(((t.getTime() - yearStart.getTime()) / 86_400_000 + 1) / 7);
}

export function greeting(d: Date): string {
  const h = d.getHours();
  if (h < 5) return 'Bonne nuit';
  if (h < 12) return 'Bonjour';
  if (h < 18) return 'Bon après-midi';
  return 'Bonsoir';
}

/** Part de la journée écoulée, en pourcentage. */
export const dayProgress = (d: Date): number =>
  ((d.getHours() * 3600 + d.getMinutes() * 60 + d.getSeconds()) / 86_400) * 100;

export const longDate = (d: Date): string =>
  capitalize(
    d.toLocaleDateString('fr-FR', {
      weekday: 'long',
      day: 'numeric',
      month: 'long',
      year: 'numeric',
    }),
  );

/** "2026-12-06T14:30" → "14:30" */
export const isoTime = (iso: string | undefined): string => (iso ? iso.slice(11, 16) : '--:--');
