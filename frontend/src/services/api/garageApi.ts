import type { StoredFile } from './filesApi';
import { http } from './httpClient';

export type VehicleUsage = 'ROAD' | 'TRACK' | 'MIXED' | 'COLLECTION' | 'PROJECT';
export type VehicleCondition = 'RUNNING' | 'UNDER_WORK' | 'OFF_ROAD' | 'STORED';
export type VehicleStatus = 'UP_TO_DATE' | 'DUE_SOON' | 'OVERDUE' | 'SOLD';
/** Suivi activable véhicule par véhicule. */
export type VehicleFeature =
  'MILEAGE' | 'REGISTRATION' | 'INSURANCE' | 'INSPECTION' | 'CONSUMABLES';
export type Fuel =
  'PETROL' | 'DIESEL' | 'HYBRID' | 'ELECTRIC' | 'ETHANOL' | 'FLEX_FUEL' | 'LPG' | 'OTHER';
export type Gearbox = 'MANUAL' | 'AUTOMATIC' | 'DUAL_CLUTCH' | 'SEQUENTIAL';
export type Drivetrain = 'FRONT' | 'REAR' | 'ALL';
export type MaintenanceType =
  | 'ENGINE_OIL'
  | 'TRANSMISSION_OIL'
  | 'FILTERS'
  | 'SPARK_PLUGS'
  | 'TIMING'
  | 'BRAKE_FLUID'
  | 'COOLANT'
  | 'BRAKES'
  | 'TYRES'
  | 'ALIGNMENT'
  | 'SUSPENSION'
  | 'BATTERY'
  | 'SERVICE'
  | 'REPAIR'
  | 'INSPECTION'
  | 'REMINDER'
  | 'OTHER';
export type DocumentKind =
  | 'REGISTRATION'
  | 'INSURANCE'
  | 'INSPECTION'
  | 'PURCHASE_INVOICE'
  | 'MAINTENANCE_INVOICE'
  | 'MANUAL'
  | 'CERTIFICATE'
  | 'ALIGNMENT_REPORT'
  | 'DYNO_REPORT'
  | 'OTHER';
export type ExpenseCategory =
  | 'PURCHASE'
  | 'MAINTENANCE'
  | 'REPAIR'
  | 'INSURANCE'
  | 'INSPECTION'
  | 'UPGRADE'
  | 'ACCESSORY'
  | 'OTHER';
export type UpgradeStatus =
  'IDEA' | 'TO_BUY' | 'ORDERED' | 'IN_PROGRESS' | 'ON_HOLD' | 'DONE' | 'ABANDONED';
export type UpgradePriority = 'HIGH' | 'MEDIUM' | 'LOW';
export type UpgradeCategory =
  | 'ENGINE'
  | 'EXHAUST'
  | 'TRANSMISSION'
  | 'SUSPENSION'
  | 'BRAKES'
  | 'WHEELS'
  | 'EXTERIOR'
  | 'INTERIOR'
  | 'ELECTRONICS'
  | 'SAFETY'
  | 'OTHER';
export type AlertLevel = 'OK' | 'DUE_SOON' | 'OVERDUE';
export type HistoryType =
  'PURCHASE' | 'MILEAGE' | 'MAINTENANCE' | 'REPAIR' | 'UPGRADE' | 'EXPENSE' | 'DOCUMENT' | 'SALE';

/** Échéance calculée par le serveur : entretien, rappel ou document qui expire. */
export interface DueItem {
  source: 'SCHEDULE' | 'DOCUMENT';
  id: string;
  vehicleId: string;
  vehicleName: string;
  kind: MaintenanceType | DocumentKind;
  title: string | null;
  level: AlertLevel;
  dueOn: string | null;
  remainingDays: number | null;
  dueKm: number | null;
  /** Kilomètres restants, négatif en retard. */
  remainingKm: number | null;
  recurring: boolean;
  snoozedUntil: string | null;
}

export interface VehicleCard {
  id: string;
  name: string;
  make: string;
  model: string;
  modelYear: number | null;
  licensePlate: string | null;
  powerHp: number | null;
  usage: VehicleUsage;
  condition: VehicleCondition;
  features: VehicleFeature[];
  mileageKm: number | null;
  photoId: string | null;
  status: VehicleStatus;
  nextDue: DueItem | null;
  /** Dépenses de l'année, hors achat. */
  spentThisYear: number;
  archived: boolean;
}

export interface VehicleIdentity {
  name: string | null;
  make: string;
  model: string;
  trimLevel: string | null;
  modelYear: number | null;
  color: string | null;
  licensePlate: string | null;
  vin: string | null;
}

export interface VehicleSpecs {
  powerHp: number | null;
  fuel: Fuel | null;
  gearbox: Gearbox | null;
  drivetrain: Drivetrain | null;
}

export interface VehicleFinance {
  purchasedOn: string | null;
  purchasePrice: number | null;
  purchaseMileageKm: number | null;
  estimatedValue: number | null;
  soldOn: string | null;
  salePrice: number | null;
}

export interface VehicleDetails {
  card: VehicleCard;
  identity: VehicleIdentity;
  specs: VehicleSpecs;
  finance: VehicleFinance;
  notes: string | null;
  photo: StoredFile | null;
  dueItems: DueItem[];
  consumables: { type: MaintenanceType; lastOn: string; sinceKm: number | null }[];
  paperwork: {
    feature: VehicleFeature;
    expiresOn: string | null;
    level: AlertLevel | null;
    documentId: string | null;
  }[];
}

/** Fiche envoyée à la création et à la modification. */
export interface VehicleSheet {
  identity: VehicleIdentity;
  specs: VehicleSpecs;
  finance: VehicleFinance;
  usage: VehicleUsage;
  condition: VehicleCondition;
  features: VehicleFeature[];
  mileageKm: number | null;
  notes: string | null;
}

export interface MaintenanceDraft {
  type: MaintenanceType;
  title: string | null;
  description: string | null;
  doneOn: string;
  mileageKm: number | null;
  selfMade: boolean;
  provider: string | null;
  parts: string | null;
  partsCost: number | null;
  laborCost: number | null;
  /** Total ; à défaut, pièces et main-d'œuvre sont additionnées par le serveur. */
  totalCost: number | null;
  notes: string | null;
  fileIds: string[];
}

export interface Maintenance extends Omit<MaintenanceDraft, 'fileIds'> {
  id: string;
  vehicleId: string;
  scheduleId: string | null;
  files: StoredFile[];
}

/** Avec une périodicité, le serveur calcule l'échéance ; sinon elle est donnée. */
export interface ScheduleDraft {
  type: MaintenanceType;
  title: string | null;
  description: string | null;
  intervalMonths: number | null;
  intervalKm: number | null;
  lastOn: string | null;
  lastKm: number | null;
  dueOn: string | null;
  dueKm: number | null;
  leadDays: number | null;
  leadKm: number | null;
}

export interface Schedule extends ScheduleDraft {
  id: string;
  vehicleId: string;
  recurring: boolean;
  active: boolean;
  state: DueItem | null;
}

export interface DocumentDraft {
  kind: DocumentKind;
  title: string | null;
  description: string | null;
  issuedOn: string | null;
  expiresOn: string | null;
  /** Rappel avant expiration, en jours ; `null` pour ne pas être alerté. */
  reminderDays: number | null;
  fileIds: string[];
}

export interface VehicleDocument extends Omit<DocumentDraft, 'fileIds'> {
  id: string;
  vehicleId: string;
  state: DueItem | null;
  files: StoredFile[];
}

export interface UpgradeDraft {
  title: string;
  description: string | null;
  category: UpgradeCategory;
  priority: UpgradePriority;
  status: UpgradeStatus;
  estimatedCost: number | null;
  actualCost: number | null;
  supplier: string | null;
  partReference: string | null;
  productUrl: string | null;
  notes: string | null;
  doneOn: string | null;
  fileIds: string[];
}

export interface Upgrade extends Omit<UpgradeDraft, 'fileIds'> {
  id: string;
  vehicleId: string;
  position: number;
  files: StoredFile[];
}

export interface UpgradeBoard {
  upgrades: Upgrade[];
  /** Budget estimé de ce qui reste à faire. */
  plannedBudget: number;
  /** Coût réel de ce qui est réalisé. */
  spent: number;
}

export interface ExpenseDraft {
  category: ExpenseCategory;
  title: string;
  amount: number;
  spentOn: string;
  supplier: string | null;
  notes: string | null;
}

/** Dépense, saisie à la main ou lue depuis l'opération d'où elle vient. */
export interface LedgerEntry {
  origin: 'MANUAL' | 'MAINTENANCE' | 'UPGRADE' | 'PURCHASE';
  id: string;
  vehicleId: string;
  category: ExpenseCategory;
  kind: MaintenanceType | null;
  title: string | null;
  supplier: string | null;
  notes: string | null;
  spentOn: string | null;
  amount: number;
}

/** Mois `2026-12` ou année `2026`, hors achat. */
export interface PeriodTotal {
  period: string;
  total: number;
}

export interface ExpenseReport {
  entries: LedgerEntry[];
  /** Somme des dépenses, hors achat. */
  total: number;
  /** Prix d'achat, compté à part. */
  purchase: number;
  byCategory: { category: ExpenseCategory; total: number }[];
  /** Dépenses par kilomètre depuis l'achat ; `null` si la distance est inconnue. */
  costPerKm: number | null;
  byMonth: PeriodTotal[];
  byYear: PeriodTotal[];
}

export interface HistoryEvent {
  type: HistoryType;
  /** Élément d'origine, à ouvrir depuis la chronologie. */
  id: string;
  date: string;
  kind: MaintenanceType | DocumentKind | ExpenseCategory | UpgradeCategory | null;
  title: string | null;
  detail: string | null;
  mileageKm: number | null;
  amount: number | null;
}

export interface GarageSummary {
  vehicleCount: number;
  dueSoon: number;
  overdue: number;
  nextDue: DueItem[];
}

export interface ExpenseFilter {
  category?: ExpenseCategory;
  from?: string;
  to?: string;
}

interface Created {
  id: string;
}

const GARAGE = '/garage';
const vehicle = (id: string) => `${GARAGE}/vehicles/${id}`;

/**
 * API du module Mon Garage. Les échéances, les statuts et les statistiques sont calculés par
 * le serveur ; `today` est la date du jour de l'utilisateur (`AAAA-MM-JJ`).
 */
export const garageApi = {
  summary: (today: string) => http.get<GarageSummary>(`${GARAGE}/summary`, { query: { today } }),
  alerts: (today: string) => http.get<DueItem[]>(`${GARAGE}/alerts`, { query: { today } }),
  usages: () => http.get<{ usage: VehicleUsage; features: VehicleFeature[] }[]>(`${GARAGE}/usages`),

  vehicles: (today: string) => http.get<VehicleCard[]>(`${GARAGE}/vehicles`, { query: { today } }),
  vehicle: (id: string, today: string) =>
    http.get<VehicleDetails>(vehicle(id), { query: { today } }),
  createVehicle: (sheet: VehicleSheet, today: string) =>
    http.post<Created>(`${GARAGE}/vehicles`, sheet, { query: { today } }),
  updateVehicle: (id: string, sheet: VehicleSheet, today: string) =>
    http.put(vehicle(id), sheet, { query: { today } }),
  setArchived: (id: string, archived: boolean) => http.put(`${vehicle(id)}/archived`, { archived }),
  setPhoto: (id: string, fileId: string | null) => http.put(`${vehicle(id)}/photo`, { fileId }),
  updateMileage: (id: string, readOn: string, mileageKm: number) =>
    http.put(`${vehicle(id)}/mileage`, { readOn, mileageKm }),
  deleteVehicle: (id: string) => http.delete(vehicle(id)),
  history: (id: string, type?: HistoryType) =>
    http.get<HistoryEvent[]>(`${vehicle(id)}/history`, { query: { type } }),

  maintenance: (vehicleId: string) => http.get<Maintenance[]>(`${vehicle(vehicleId)}/maintenance`),
  /** Avec `scheduleId`, clôt aussi l'échéance et prépare la suivante. */
  createMaintenance: (vehicleId: string, draft: MaintenanceDraft, scheduleId?: string) =>
    http.post<Created>(`${vehicle(vehicleId)}/maintenance`, draft, { query: { scheduleId } }),
  updateMaintenance: (id: string, draft: MaintenanceDraft) =>
    http.put(`${GARAGE}/maintenance/${id}`, draft),
  deleteMaintenance: (id: string) => http.delete(`${GARAGE}/maintenance/${id}`),

  schedules: (vehicleId: string, today: string) =>
    http.get<Schedule[]>(`${vehicle(vehicleId)}/schedules`, { query: { today } }),
  createSchedule: (vehicleId: string, draft: ScheduleDraft) =>
    http.post<Created>(`${vehicle(vehicleId)}/schedules`, draft),
  updateSchedule: (id: string, draft: ScheduleDraft) =>
    http.put(`${GARAGE}/schedules/${id}`, draft),
  deleteSchedule: (id: string) => http.delete(`${GARAGE}/schedules/${id}`),
  snoozeSchedule: (id: string, until: string | null) =>
    http.put(`${GARAGE}/schedules/${id}/snoozed`, { until }),
  setScheduleActive: (id: string, active: boolean) =>
    http.put(`${GARAGE}/schedules/${id}/active`, { active }),
  completeSchedule: (id: string, doneOn: string) =>
    http.post(`${GARAGE}/schedules/${id}/completions`, { doneOn }),

  documents: (vehicleId: string, today: string) =>
    http.get<VehicleDocument[]>(`${vehicle(vehicleId)}/documents`, { query: { today } }),
  createDocument: (vehicleId: string, draft: DocumentDraft) =>
    http.post<Created>(`${vehicle(vehicleId)}/documents`, draft),
  updateDocument: (id: string, draft: DocumentDraft) =>
    http.put(`${GARAGE}/documents/${id}`, draft),
  deleteDocument: (id: string) => http.delete(`${GARAGE}/documents/${id}`),
  snoozeDocument: (id: string, until: string | null) =>
    http.put(`${GARAGE}/documents/${id}/snoozed`, { until }),

  upgrades: (vehicleId: string) => http.get<UpgradeBoard>(`${vehicle(vehicleId)}/upgrades`),
  createUpgrade: (vehicleId: string, draft: UpgradeDraft) =>
    http.post<Created>(`${vehicle(vehicleId)}/upgrades`, draft),
  updateUpgrade: (id: string, draft: UpgradeDraft) => http.put(`${GARAGE}/upgrades/${id}`, draft),
  setUpgradeStatus: (id: string, status: UpgradeStatus) =>
    http.put(`${GARAGE}/upgrades/${id}/status`, { status }),
  orderUpgrades: (ids: string[]) => http.put(`${GARAGE}/upgrades/order`, { ids }),
  deleteUpgrade: (id: string) => http.delete(`${GARAGE}/upgrades/${id}`),

  expenses: (vehicleId: string, today: string, filter: ExpenseFilter = {}) =>
    http.get<ExpenseReport>(`${vehicle(vehicleId)}/expenses`, { query: { today, ...filter } }),
  createExpense: (vehicleId: string, draft: ExpenseDraft) =>
    http.post<Created>(`${vehicle(vehicleId)}/expenses`, draft),
  updateExpense: (id: string, draft: ExpenseDraft) => http.put(`${GARAGE}/expenses/${id}`, draft),
  deleteExpense: (id: string) => http.delete(`${GARAGE}/expenses/${id}`),
};
