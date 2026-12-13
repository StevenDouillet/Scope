import { t } from '@/i18n';

/** Pictogrammes disponibles. */
export type WeatherIconKind =
  'sun' | 'moon' | 'partly' | 'cloud' | 'fog' | 'rain' | 'snow' | 'storm';

export interface WeatherCondition {
  label: string;
  icon: WeatherIconKind;
}

/** Code WMO renvoyé par Open-Meteo → libellé (langue courante) et pictogramme (repris de l'existant). */
export function weatherCondition(code: number, isDay = true): WeatherCondition {
  if (code === 0)
    return isDay
      ? { label: t('weather.code.sunny'), icon: 'sun' }
      : { label: t('weather.code.clear'), icon: 'moon' };
  if (code === 1) return { label: t('weather.code.mostlyClear'), icon: isDay ? 'partly' : 'moon' };
  if (code === 2) return { label: t('weather.code.partlyCloudy'), icon: 'partly' };
  if (code === 3) return { label: t('weather.code.overcast'), icon: 'cloud' };
  if (code === 45 || code === 48) return { label: t('weather.code.fog'), icon: 'fog' };
  if (code >= 51 && code <= 57) return { label: t('weather.code.drizzle'), icon: 'rain' };
  if (code >= 61 && code <= 67)
    return {
      label: code >= 65 ? t('weather.code.heavyRain') : t('weather.code.rain'),
      icon: 'rain',
    };
  if (code >= 71 && code <= 77) return { label: t('weather.code.snow'), icon: 'snow' };
  if (code >= 80 && code <= 82) return { label: t('weather.code.showers'), icon: 'rain' };
  if (code === 85 || code === 86) return { label: t('weather.code.snowShowers'), icon: 'snow' };
  if (code >= 95) return { label: t('weather.code.storm'), icon: 'storm' };
  return { label: '—', icon: 'cloud' };
}
