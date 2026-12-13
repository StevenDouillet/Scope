/** Pictogrammes disponibles. */
export type WeatherIconKind =
  'sun' | 'moon' | 'partly' | 'cloud' | 'fog' | 'rain' | 'snow' | 'storm';

export interface WeatherCondition {
  label: string;
  icon: WeatherIconKind;
}

/** Code WMO renvoyé par Open-Meteo → libellé français et pictogramme (repris de l'existant). */
export function weatherCondition(code: number, isDay = true): WeatherCondition {
  if (code === 0)
    return isDay ? { label: 'Ensoleillé', icon: 'sun' } : { label: 'Ciel dégagé', icon: 'moon' };
  if (code === 1) return { label: 'Plutôt dégagé', icon: isDay ? 'partly' : 'moon' };
  if (code === 2) return { label: 'Partiellement nuageux', icon: 'partly' };
  if (code === 3) return { label: 'Couvert', icon: 'cloud' };
  if (code === 45 || code === 48) return { label: 'Brouillard', icon: 'fog' };
  if (code >= 51 && code <= 57) return { label: 'Bruine', icon: 'rain' };
  if (code >= 61 && code <= 67)
    return { label: code >= 65 ? 'Forte pluie' : 'Pluie', icon: 'rain' };
  if (code >= 71 && code <= 77) return { label: 'Neige', icon: 'snow' };
  if (code >= 80 && code <= 82) return { label: 'Averses', icon: 'rain' };
  if (code === 85 || code === 86) return { label: 'Averses de neige', icon: 'snow' };
  if (code >= 95) return { label: 'Orage', icon: 'storm' };
  return { label: '—', icon: 'cloud' };
}
