import {
  garageApi,
  type DocumentKind,
  type LedgerEntry,
  type Maintenance,
  type MaintenanceType,
  type Schedule,
  type Upgrade,
  type UpgradeStatus,
  type VehicleCard,
  type VehicleDetails,
  type VehicleDocument,
} from '@/services/api/garageApi';
import { localIsoDate } from '@/utils/date';

/** Fenêtre de saisie du garage, avec l'élément à modifier ou les valeurs de départ. */
export type GarageDialog =
  | { kind: 'vehicle'; details?: VehicleDetails }
  | { kind: 'mileage'; vehicle: VehicleCard }
  | {
      kind: 'maintenance';
      vehicle: VehicleCard;
      record?: Maintenance;
      /** Échéance que cet entretien réalise. */
      schedule?: { id: string; type: MaintenanceType; title: string | null };
    }
  | { kind: 'schedule'; vehicle: VehicleCard; schedule?: Schedule; reminder?: boolean }
  | {
      kind: 'document';
      vehicle: VehicleCard;
      document?: VehicleDocument;
      documentKind?: DocumentKind;
    }
  | { kind: 'expense'; vehicle: VehicleCard; entry?: LedgerEntry }
  | {
      kind: 'upgrade';
      vehicle: VehicleCard;
      upgrade?: Upgrade;
      status?: UpgradeStatus;
    };

/** Élément consultable depuis l'historique, les dépenses ou une alerte. */
export type OperationKind = 'maintenance' | 'schedule' | 'document' | 'upgrade' | 'expense';

export const today = (): string => localIsoDate(new Date());

/**
 * Retrouve un élément et prépare sa fenêtre de modification.
 *
 * @returns `null` si l'élément n'existe plus.
 */
export async function dialogFor(
  vehicle: VehicleCard,
  kind: OperationKind,
  id: string,
): Promise<GarageDialog | null> {
  const same = (item: { id: string }) => item.id === id;
  switch (kind) {
    case 'maintenance': {
      const record = (await garageApi.maintenance(vehicle.id)).find(same);
      return record ? { kind, vehicle, record } : null;
    }
    case 'schedule': {
      const schedule = (await garageApi.schedules(vehicle.id, today())).find(same);
      return schedule ? { kind, vehicle, schedule } : null;
    }
    case 'document': {
      const document = (await garageApi.documents(vehicle.id, today())).find(same);
      return document ? { kind, vehicle, document } : null;
    }
    case 'upgrade': {
      const upgrade = (await garageApi.upgrades(vehicle.id)).upgrades.find(same);
      return upgrade ? { kind, vehicle, upgrade } : null;
    }
    case 'expense': {
      const { entries } = await garageApi.expenses(vehicle.id, today());
      const entry = entries.find((e) => e.origin === 'MANUAL' && e.id === id);
      return entry ? { kind, vehicle, entry } : null;
    }
  }
}
