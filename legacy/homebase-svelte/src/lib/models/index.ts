/** Statut d'une tâche du quotidien. */
export type TaskStatus = 'todo' | 'doing' | 'waiting' | 'done';

export interface Task {
  id: string;
  text: string;
  status: TaskStatus;
  prio: boolean;
  created: number;
  /** Échéance au format AAAA-MM-JJ. */
  deadline?: string | null;
}

export type TaskFilter = 'active' | TaskStatus | 'all';

/** Statut d'un projet / d'une idée. */
export type ProjectStatus = 'idea' | 'active' | 'paused' | 'done';

export interface Subtask {
  id: string;
  text: string;
  done: boolean;
}

export interface Project {
  id: string;
  text: string;
  status: ProjectStatus;
  subtasks: Subtask[];
  created: number;
  /** Échéance au format AAAA-MM-JJ. */
  deadline?: string | null;
}

/** Étape d'une candidature. */
export type JobStatus = 'wishlist' | 'applied' | 'interview' | 'offer' | 'rejected';

export interface JobApplication {
  id: string;
  company: string;
  role: string;
  url: string;
  status: JobStatus;
  /** Date de candidature (timestamp), absente tant qu'on n'a pas postulé. */
  appliedAt: number | null;
  /** Dernier mouvement (candidature, relance, changement d'étape). */
  updated: number;
  notes: string;
  created: number;
  /** Échéance au format AAAA-MM-JJ. */
  deadline?: string | null;
}

export type JobFilter = 'all' | 'followup' | JobStatus;

export interface Shortcut {
  id: string;
  name: string;
  url: string;
}

export interface Settings {
  baseName: string;
  /** Prénom affiché dans le message d'accueil. */
  firstName: string;
}

export interface Coordinates {
  lat: number;
  lon: number;
}

export interface Place extends Coordinates {
  name: string;
  country: string;
  /** Position estimée depuis l'adresse IP (précision ~ ville). */
  approximate?: boolean;
}

export interface CurrentWeather {
  time: string;
  temperature: number;
  apparentTemperature: number;
  humidity: number;
  windSpeed: number;
  code: number;
  isDay: boolean;
}

export interface HourlyPoint {
  time: string;
  temperature: number;
  precipitationProbability: number;
}

export interface DailyForecast {
  date: string;
  code: number;
  min: number;
  max: number;
  precipitationProbability: number;
  sunrise: string;
  sunset: string;
  uvIndexMax: number | null;
}

export interface Forecast {
  current: CurrentWeather;
  hourly: HourlyPoint[];
  daily: DailyForecast[];
}

export type WeatherIconKind =
  'sun' | 'moon' | 'partly' | 'cloud' | 'fog' | 'rain' | 'snow' | 'storm';

export interface WeatherCondition {
  label: string;
  icon: WeatherIconKind;
}

export type PageId = 'overview' | 'meteo' | 'taches' | 'projets' | 'emploi' | 'raccourcis';
