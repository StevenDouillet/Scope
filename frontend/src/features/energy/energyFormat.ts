import { intlLocale, t } from '@/i18n';
import type { EnergyPeriod, EnergyReport } from '@/services/api/energyApi';
import { capitalize, dateOf, longDate, monthLabel, shortDayName } from '@/utils/date';
import { formatDate } from '@/utils/format';

const withUnit = (value: number, unit: string, digits: number): string =>
  `${value.toLocaleString(intlLocale(), { maximumFractionDigits: digits })} ${unit}`;

/** Énergie en kWh : « 9,3 kWh », « 312 kWh ». */
export const formatKwh = (wh: number): string => withUnit(wh / 1000, 'kWh', wh >= 100_000 ? 0 : 1);

/** Puissance : « 350 W », « 2,7 kW ». */
export const formatWatts = (watts: number): string =>
  watts >= 1000 ? withUnit(watts / 1000, 'kW', 1) : withUnit(watts, 'W', 0);

/** Puissance apparente, celle de l'abonnement : « 4,2 kVA ». */
export const formatKva = (va: number): string => withUnit(va / 1000, 'kVA', 1);

/** Écart signé : « +12 % », « −8 % ». */
export const formatChange = (percent: number): string =>
  `${percent > 0 ? '+' : percent < 0 ? '−' : ''}${String(Math.abs(percent))} %`;

/** Heure locale du compteur, lue dans la date elle-même : « 14:30 ». */
export const meterTime = (iso: string): string => iso.slice(11, 16);

/** « Mercredi 30 décembre 2026 », « 28 déc. 2026 – 3 janv. 2027 », « Décembre 2026 », « 2026 ». */
export function periodLabel(period: EnergyPeriod, { from, to }: EnergyReport): string {
  switch (period) {
    case 'DAY':
      return longDate(dateOf(from));
    case 'WEEK':
      return `${formatDate(from)} – ${formatDate(to)}`;
    case 'MONTH':
      return monthLabel(from);
    case 'YEAR':
      return from.slice(0, 4);
  }
}

interface Column {
  key: string;
  label: string;
  title: string;
  value: number;
}

/** Heures écrites sous la courbe d'un jour : toutes les quatre heures. */
const HOUR_LABEL_STEP = 4;

/** Heure sous un graphique, vide entre deux repères : « 4 h ». */
export const hourLabel = (hour: number): string =>
  hour % HOUR_LABEL_STEP === 0 ? `${String(hour)} h` : '';

/** Colonnes du graphique ; une mesure pas encore reçue est signalée dans l'infobulle. */
export function reportColumns(period: EnergyPeriod, report: EnergyReport): Column[] {
  return report.points.map(({ start, value }) => {
    const { label, title } = columnText(period, start);
    return {
      key: start,
      label,
      title: value === null ? `${title} · ${t('energy.missing')}` : title,
      value: value ?? 0,
    };
  });
}

function columnText(period: EnergyPeriod, start: string): { label: string; title: string } {
  if (period === 'DAY') {
    const time = meterTime(start);
    const [hour = '', minute = ''] = time.split(':');
    return { label: minute === '00' ? hourLabel(Number(hour)) : '', title: time };
  }
  if (period === 'YEAR') {
    const month = dateOf(`${start}-01`);
    return {
      label: month.toLocaleDateString(intlLocale(), { month: 'narrow' }),
      title: capitalize(month.toLocaleDateString(intlLocale(), { month: 'long' })),
    };
  }
  const day = dateOf(start);
  const title = `${shortDayName(day)} ${formatDate(start)}`;
  if (period === 'WEEK') return { label: shortDayName(day), title };
  // Un mois entier : un numéro sur cinq suffit.
  const number = day.getDate();
  return { label: number === 1 || number % 5 === 0 ? String(number) : '', title };
}
