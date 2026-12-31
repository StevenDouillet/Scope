import { http } from './httpClient';

export type EnergyPeriod = 'DAY' | 'WEEK' | 'MONTH' | 'YEAR';

/** Tarif TTC. Avec un prix creux, `price` est celui des heures pleines. */
export interface Tariff {
  price: number;
  offPeakPrice: number | null;
  /** Heures `HH:mm` ou `HH:mm:ss` ; une plage passe minuit si la fin précède le début. */
  offPeakRanges: { start: string; end: string }[];
  monthlyFee: number;
}

/** Compteur relié. Son jeton, secret, n'est jamais renvoyé. */
export interface EnergyMeter {
  /** Quatre derniers chiffres du numéro. */
  pointId: string;
  accessUntil: string;
  firstDay: string | null;
  lastDay: string | null;
  /** Dernier jour détaillé par demi-heure ; absent si Enedis ne collecte pas ces données. */
  lastLoadDay: string | null;
  tariff: Tariff | null;
  /** Message si la dernière lecture a échoué. */
  problem: string | null;
}

export interface EnergyStatus {
  /** `null` tant qu'aucun compteur n'est relié. */
  meter: EnergyMeter | null;
}

/** Consommation d'une période, calculée par le serveur. */
export interface EnergyReport {
  from: string;
  to: string;
  /** Watts par intervalle pour un jour, sinon wattheures par jour ou par mois. */
  points: { start: string; value: number | null }[];
  knownDays: number;
  totalWh: number;
  /** Écart par jour avec le même nombre de jours de la période précédente. */
  changePercent: number | null;
  cost: { energy: number; subscription: number; total: number } | null;
  offPeakPercent: number | null;
  /** Puissance consommée en permanence. */
  baseWatts: number | null;
  /** Coût d'une année de consommation permanente. */
  baseYearlyCost: number | null;
  peak: { at: string; va: number } | null;
  /** Mois entier estimé, pour le seul mois en cours. */
  projection: { wh: number; cost: number | null } | null;
  insights: UsageInsights;
}

/**
 * Indices tirés de la courbe de charge. Le compteur ne mesure qu'un total : aucun appareil
 * n'est identifié.
 */
export interface UsageInsights {
  /** Jours dont le détail par demi-heure est connu. */
  detailedDays: number;
  /** Parts en pourcentage. */
  breakdown: { permanent: number; surges: number; other: number } | null;
  /** 24 puissances moyennes, ou aucune. */
  hourlyWatts: number[];
  /** Du lundi au dimanche, ou aucune valeur. */
  weekdayWh: number[];
  /** Fortes consommations qui reviennent presque chaque jour à la même heure. */
  habits: { start: string; end: string; watts: number }[];
  surges: { start: string; end: string; wh: number }[];
  highestDay: { day: string; wh: number } | null;
  lowestDay: { day: string; wh: number } | null;
}

export const energyApi = {
  status: () => http.get<EnergyStatus>('/energy/meter'),
  /** Importe aussitôt l'historique : quelques secondes. */
  connect: (token: string) => http.put<EnergyStatus>('/energy/meter', { token }),
  disconnect: () => http.delete('/energy/meter'),
  changeTariff: (tariff: Tariff) => http.put<EnergyStatus>('/energy/tariff', tariff),
  /** Lit les nouvelles mesures ; sans effet si le serveur les a déjà. */
  sync: () => http.post<EnergyStatus>('/energy/sync'),
  /** Sans date, la période du dernier jour connu. */
  report: (period: EnergyPeriod, date?: string) =>
    http.get<EnergyReport>('/energy/report', { query: { period, date } }),
};
