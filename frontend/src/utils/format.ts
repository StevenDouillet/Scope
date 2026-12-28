import { intlLocale } from '@/i18n';
import { parseDeadline } from './deadlines';

/** Nombre avec séparateur de milliers : « 45 800 ». */
export const formatNumber = (value: number): string => value.toLocaleString(intlLocale());

/** Montant en euros ; les centimes ne s'affichent que s'il y en a : « 1 250 € », « 180,50 € ». */
export const formatMoney = (value: number): string =>
  value.toLocaleString(intlLocale(), {
    style: 'currency',
    currency: 'EUR',
    minimumFractionDigits: Number.isInteger(value) ? 0 : 2,
    maximumFractionDigits: 2,
  });

/** Montant arrondi à l'euro, pour les grands indicateurs. */
export const formatRoundMoney = (value: number): string => formatMoney(Math.round(value));

/** Date `AAAA-MM-JJ` lisible : « 14 déc. 2026 ». */
export function formatDate(iso: string): string {
  const time = parseDeadline(iso);
  return time === null
    ? iso
    : new Date(time).toLocaleDateString(intlLocale(), {
        day: 'numeric',
        month: 'short',
        year: 'numeric',
      });
}

/** Taille d'un fichier : « 340 Ko », « 2,1 Mo ». */
export function formatFileSize(bytes: number): string {
  const mega = bytes >= 1_000_000;
  return (mega ? bytes / 1_000_000 : Math.max(1, bytes / 1000)).toLocaleString(intlLocale(), {
    style: 'unit',
    unit: mega ? 'megabyte' : 'kilobyte',
    unitDisplay: 'short',
    maximumFractionDigits: mega ? 1 : 0,
  });
}
