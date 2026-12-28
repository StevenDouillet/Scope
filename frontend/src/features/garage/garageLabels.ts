import type { KanbanColumn } from '@/components/ui/kanban';
import { labelled, t, tn, type MessageKey } from '@/i18n';
import type {
  AlertLevel,
  DocumentKind,
  Drivetrain,
  DueItem,
  ExpenseCategory,
  Fuel,
  Gearbox,
  HistoryType,
  MaintenanceType,
  UpgradeCategory,
  UpgradePriority,
  UpgradeStatus,
  VehicleCard,
  VehicleCondition,
  VehicleFeature,
  VehicleStatus,
  VehicleUsage,
} from '@/services/api/garageApi';
import { formatNumber } from '@/utils/format';

/** Choix d'une liste, relu dans la langue courante. */
interface Option<V extends string> {
  value: V;
  readonly label: string;
}

const optionsOf = <V extends string>(keys: Record<V, MessageKey>): readonly Option<V>[] =>
  (Object.entries(keys) as [V, MessageKey][]).map(([value, key]) => labelled(value, key));

const USAGE: Record<VehicleUsage, MessageKey> = {
  ROAD: 'garage.usage.road',
  TRACK: 'garage.usage.track',
  MIXED: 'garage.usage.mixed',
  COLLECTION: 'garage.usage.collection',
  PROJECT: 'garage.usage.project',
};
const CONDITION: Record<VehicleCondition, MessageKey> = {
  RUNNING: 'garage.condition.running',
  UNDER_WORK: 'garage.condition.underWork',
  OFF_ROAD: 'garage.condition.offRoad',
  STORED: 'garage.condition.stored',
};
const STATUS: Record<VehicleStatus, MessageKey> = {
  UP_TO_DATE: 'garage.status.upToDate',
  DUE_SOON: 'garage.status.dueSoon',
  OVERDUE: 'garage.status.overdue',
  SOLD: 'garage.status.sold',
};
const FEATURE: Record<VehicleFeature, MessageKey> = {
  MILEAGE: 'garage.feature.mileage',
  REGISTRATION: 'garage.feature.registration',
  INSURANCE: 'garage.feature.insurance',
  INSPECTION: 'garage.feature.inspection',
  CONSUMABLES: 'garage.feature.consumables',
};
const FUEL: Record<Fuel, MessageKey> = {
  PETROL: 'garage.fuel.petrol',
  DIESEL: 'garage.fuel.diesel',
  HYBRID: 'garage.fuel.hybrid',
  ELECTRIC: 'garage.fuel.electric',
  ETHANOL: 'garage.fuel.ethanol',
  FLEX_FUEL: 'garage.fuel.flexFuel',
  LPG: 'garage.fuel.lpg',
  OTHER: 'garage.fuel.other',
};
const GEARBOX: Record<Gearbox, MessageKey> = {
  MANUAL: 'garage.gearbox.manual',
  AUTOMATIC: 'garage.gearbox.automatic',
  DUAL_CLUTCH: 'garage.gearbox.dualClutch',
  SEQUENTIAL: 'garage.gearbox.sequential',
};
const DRIVETRAIN: Record<Drivetrain, MessageKey> = {
  FRONT: 'garage.drivetrain.front',
  REAR: 'garage.drivetrain.rear',
  ALL: 'garage.drivetrain.all',
};
const MAINTENANCE: Record<MaintenanceType, MessageKey> = {
  ENGINE_OIL: 'garage.maintenanceType.engineOil',
  TRANSMISSION_OIL: 'garage.maintenanceType.transmissionOil',
  FILTERS: 'garage.maintenanceType.filters',
  SPARK_PLUGS: 'garage.maintenanceType.sparkPlugs',
  TIMING: 'garage.maintenanceType.timing',
  BRAKE_FLUID: 'garage.maintenanceType.brakeFluid',
  COOLANT: 'garage.maintenanceType.coolant',
  BRAKES: 'garage.maintenanceType.brakes',
  TYRES: 'garage.maintenanceType.tyres',
  ALIGNMENT: 'garage.maintenanceType.alignment',
  SUSPENSION: 'garage.maintenanceType.suspension',
  BATTERY: 'garage.maintenanceType.battery',
  SERVICE: 'garage.maintenanceType.service',
  REPAIR: 'garage.maintenanceType.repair',
  INSPECTION: 'garage.maintenanceType.inspection',
  REMINDER: 'garage.maintenanceType.reminder',
  OTHER: 'garage.maintenanceType.other',
};
const DOCUMENT: Record<DocumentKind, MessageKey> = {
  REGISTRATION: 'garage.documentKind.registration',
  INSURANCE: 'garage.documentKind.insurance',
  INSPECTION: 'garage.documentKind.inspection',
  PURCHASE_INVOICE: 'garage.documentKind.purchaseInvoice',
  MAINTENANCE_INVOICE: 'garage.documentKind.maintenanceInvoice',
  MANUAL: 'garage.documentKind.manual',
  CERTIFICATE: 'garage.documentKind.certificate',
  ALIGNMENT_REPORT: 'garage.documentKind.alignmentReport',
  DYNO_REPORT: 'garage.documentKind.dynoReport',
  OTHER: 'garage.documentKind.other',
};
const EXPENSE: Record<ExpenseCategory, MessageKey> = {
  PURCHASE: 'garage.expenseCategory.purchase',
  MAINTENANCE: 'garage.expenseCategory.maintenance',
  REPAIR: 'garage.expenseCategory.repair',
  INSURANCE: 'garage.expenseCategory.insurance',
  INSPECTION: 'garage.expenseCategory.inspection',
  UPGRADE: 'garage.expenseCategory.upgrade',
  ACCESSORY: 'garage.expenseCategory.accessory',
  OTHER: 'garage.expenseCategory.other',
};
const UPGRADE_STATUS: Record<UpgradeStatus, MessageKey> = {
  IDEA: 'garage.upgradeStatus.idea',
  TO_BUY: 'garage.upgradeStatus.toBuy',
  ORDERED: 'garage.upgradeStatus.ordered',
  IN_PROGRESS: 'garage.upgradeStatus.inProgress',
  ON_HOLD: 'garage.upgradeStatus.onHold',
  DONE: 'garage.upgradeStatus.done',
  ABANDONED: 'garage.upgradeStatus.abandoned',
};
const PRIORITY: Record<UpgradePriority, MessageKey> = {
  HIGH: 'garage.priority.high',
  MEDIUM: 'garage.priority.medium',
  LOW: 'garage.priority.low',
};
const UPGRADE_CATEGORY: Record<UpgradeCategory, MessageKey> = {
  ENGINE: 'garage.upgradeCategory.engine',
  EXHAUST: 'garage.upgradeCategory.exhaust',
  TRANSMISSION: 'garage.upgradeCategory.transmission',
  SUSPENSION: 'garage.upgradeCategory.suspension',
  BRAKES: 'garage.upgradeCategory.brakes',
  WHEELS: 'garage.upgradeCategory.wheels',
  EXTERIOR: 'garage.upgradeCategory.exterior',
  INTERIOR: 'garage.upgradeCategory.interior',
  ELECTRONICS: 'garage.upgradeCategory.electronics',
  SAFETY: 'garage.upgradeCategory.safety',
  OTHER: 'garage.upgradeCategory.other',
};
const HISTORY: Record<HistoryType, MessageKey> = {
  PURCHASE: 'garage.historyType.purchase',
  MILEAGE: 'garage.historyType.mileage',
  MAINTENANCE: 'garage.historyType.maintenance',
  REPAIR: 'garage.historyType.repair',
  UPGRADE: 'garage.historyType.upgrade',
  EXPENSE: 'garage.historyType.expense',
  DOCUMENT: 'garage.historyType.document',
  SALE: 'garage.historyType.sale',
};

export const USAGES = optionsOf(USAGE);
export const CONDITIONS = optionsOf(CONDITION);
export const FEATURES = optionsOf(FEATURE);
export const FUELS = optionsOf(FUEL);
export const GEARBOXES = optionsOf(GEARBOX);
export const DRIVETRAINS = optionsOf(DRIVETRAIN);
export const DOCUMENT_KINDS = optionsOf(DOCUMENT);
export const EXPENSE_CATEGORIES = optionsOf(EXPENSE);
export const PRIORITIES = optionsOf(PRIORITY);
export const UPGRADE_CATEGORIES = optionsOf(UPGRADE_CATEGORY);
export const HISTORY_TYPES = optionsOf(HISTORY);
/** Tous les types d'échéance, rappel simple compris. */
export const SCHEDULE_TYPES = optionsOf(MAINTENANCE);
/** Un rappel se termine sans entretien : il n'est pas proposé à la saisie d'un entretien. */
export const MAINTENANCE_TYPES = SCHEDULE_TYPES.filter((type) => type.value !== 'REMINDER');

const UPGRADE_COLORS: Record<UpgradeStatus, string> = {
  IDEA: 'var(--color-text-muted)',
  TO_BUY: 'var(--color-warning)',
  ORDERED: 'var(--color-primary-light)',
  IN_PROGRESS: 'var(--color-primary)',
  ON_HOLD: 'var(--color-border-stronger)',
  DONE: 'var(--color-success)',
  ABANDONED: 'var(--color-danger)',
};

/** Colonnes du kanban ; le libellé porte l'icône du statut. */
export const UPGRADE_COLUMNS: readonly KanbanColumn<UpgradeStatus>[] = optionsOf(
  UPGRADE_STATUS,
).map((status) => ({
  value: status.value,
  get label() {
    return status.label;
  },
  color: UPGRADE_COLORS[status.value],
}));

export const usageLabel = (usage: VehicleUsage): string => t(USAGE[usage]);
export const conditionLabel = (condition: VehicleCondition): string => t(CONDITION[condition]);
export const statusLabel = (status: VehicleStatus): string => t(STATUS[status]);
export const featureLabel = (feature: VehicleFeature): string => t(FEATURE[feature]);
export const expenseCategoryLabel = (category: ExpenseCategory): string => t(EXPENSE[category]);
export const upgradeCategoryLabel = (category: UpgradeCategory): string =>
  t(UPGRADE_CATEGORY[category]);
export const upgradeStatusLabel = (status: UpgradeStatus): string => t(UPGRADE_STATUS[status]);
export const priorityLabel = (priority: UpgradePriority): string => t(PRIORITY[priority]);
export const historyLabel = (type: HistoryType): string => t(HISTORY[type]);

/** Intitulé saisi, ou à défaut le nom du type. */
export const maintenanceLabel = (type: MaintenanceType, title?: string | null): string =>
  title ?? t(MAINTENANCE[type]);
export const documentLabel = (kind: DocumentKind, title?: string | null): string =>
  title ?? t(DOCUMENT[kind]);

export const HISTORY_ICONS: Record<HistoryType, string> = {
  PURCHASE: '🔑',
  MILEAGE: '🧭',
  MAINTENANCE: '🔧',
  REPAIR: '🛠️',
  UPGRADE: '✨',
  EXPENSE: '💶',
  DOCUMENT: '📄',
  SALE: '🤝',
};

export const LEVEL_ICONS: Record<AlertLevel, string> = { OK: '🟢', DUE_SOON: '🟠', OVERDUE: '🔴' };
export const STATUS_ICONS: Record<VehicleStatus, string> = {
  UP_TO_DATE: '🟢',
  DUE_SOON: '🟠',
  OVERDUE: '🔴',
  SOLD: '⚪',
};

/** Kilomètres écrits avec leur unité : « 45 800 km » ; vide s'ils sont inconnus. */
export const kmText = (km: number | null): string => (km === null ? '' : `${formatNumber(km)} km`);

/** Marque et modèle, sauf s'ils servent déjà de nom faute de surnom. */
export function modelName({ name, make, model }: VehicleCard): string | null {
  const full = `${make} ${model}`;
  return full === name ? null : full;
}

export const dueLabel = (item: DueItem): string =>
  item.source === 'DOCUMENT'
    ? documentLabel(item.kind as DocumentKind, item.title)
    : maintenanceLabel(item.kind as MaintenanceType, item.title);

const parts = (
  { remainingKm, remainingDays }: DueItem,
  keep: (value: number) => boolean,
): string[] => [
  ...(remainingKm !== null && keep(remainingKm) ? [kmText(Math.abs(remainingKm))] : []),
  ...(remainingDays !== null && keep(remainingDays)
    ? [tn('garage.due.days', Math.abs(remainingDays))]
    : []),
];

/**
 * Phrase d'une échéance : « Échéance dépassée de 4 jours. » ou « À prévoir dans 850 km ou
 * 23 jours. ». En retard, seuls les critères dépassés sont cités.
 */
export function dueText(item: DueItem): string {
  if (item.level === 'OVERDUE') {
    const late = parts(item, (value) => value < 0);
    return t('garage.due.overdue', { by: late.join(` ${t('garage.due.and')} `) });
  }
  if (item.remainingDays === 0) return t('garage.due.today');
  const left = parts(item, () => true).join(` ${t('garage.due.or')} `);
  return t(item.level === 'DUE_SOON' ? 'garage.due.soon' : 'garage.due.later', { left });
}
