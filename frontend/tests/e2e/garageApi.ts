import type { Page, Route } from '@playwright/test';
import { isoDateIn } from '../support/sampleTasks';

const FEATURES = {
  ROAD: ['MILEAGE', 'REGISTRATION', 'INSURANCE', 'INSPECTION', 'CONSUMABLES'],
  TRACK: ['CONSUMABLES'],
};

interface Sheet {
  identity: {
    make: string;
    model: string;
    name: string | null;
    modelYear: number | null;
    licensePlate?: string | null;
  };
  usage: keyof typeof FEATURES;
  features: string[];
  mileageKm: number | null;
}

/**
 * Simule l'API du garage : une BMW dont les plaquettes sont en retard, et l'enregistrement
 * d'un véhicule ou d'un entretien. Les calculs réels sont testés côté serveur.
 *
 * @returns Demandes d'écriture reçues, pour vérifier ce que l'interface a envoyé.
 */
export async function installGarageApi(page: Page): Promise<{ path: string; body: unknown }[]> {
  const requests: { path: string; body: unknown }[] = [];
  let overdue = true;

  const due = () => ({
    source: 'SCHEDULE',
    id: 's1',
    vehicleId: 'v1',
    vehicleName: 'BMW M2',
    kind: 'BRAKES',
    title: 'Plaquettes avant',
    level: 'OVERDUE',
    dueOn: isoDateIn(-4),
    remainingDays: -4,
    dueKm: null,
    remainingKm: null,
    recurring: false,
    snoozedUntil: null,
  });
  const cardOf = (id: string, sheet: Sheet) => ({
    id,
    name: sheet.identity.name ?? `${sheet.identity.make} ${sheet.identity.model}`,
    make: sheet.identity.make,
    model: sheet.identity.model,
    modelYear: sheet.identity.modelYear,
    licensePlate: sheet.identity.licensePlate ?? null,
    powerHp: null,
    usage: sheet.usage,
    condition: 'RUNNING',
    features: sheet.features,
    mileageKm: sheet.mileageKm,
    photoId: null,
    status: id === 'v1' && overdue ? 'OVERDUE' : 'UP_TO_DATE',
    nextDue: id === 'v1' && overdue ? due() : null,
    spentThisYear: 0,
    archived: false,
  });
  const sheets = new Map<string, Sheet>([
    [
      'v1',
      {
        identity: { make: 'BMW', model: 'M2', name: null, modelYear: 2018 },
        usage: 'ROAD',
        features: FEATURES.ROAD,
        mileageKm: 68400,
      },
    ],
  ]);
  const detailsOf = (id: string, sheet: Sheet) => ({
    card: cardOf(id, sheet),
    identity: { trimLevel: null, color: null, licensePlate: null, vin: null, ...sheet.identity },
    specs: {
      powerHp: null,
      fuel: null,
      gearbox: null,
      drivetrain: null,
    },
    finance: {
      purchasedOn: null,
      purchasePrice: null,
      purchaseMileageKm: null,
      estimatedValue: null,
      soldOn: null,
      salePrice: null,
    },
    notes: null,
    photo: null,
    dueItems: id === 'v1' && overdue ? [due()] : [],
    consumables: [],
    paperwork: [],
  });

  const respond = (route: Route): Promise<void> => {
    const request = route.request();
    const url = new URL(request.url());
    const path = url.pathname.replace('/api/v1/garage', '');
    if (request.method() !== 'GET') {
      const body = request.postDataJSON() as unknown;
      requests.push({ path: path + url.search.replace(/[?&]today=[^&]*/, ''), body });
      if (path === '/vehicles') {
        sheets.set('v2', body as Sheet);
        return route.fulfill({ status: 201, json: { id: 'v2' } });
      }
      if (path === '/vehicles/v1/maintenance') overdue = false;
      return route.fulfill({ status: 201, json: { id: 'new' } });
    }
    const cards = [...sheets].map(([id, sheet]) => cardOf(id, sheet));
    if (path === '/summary') {
      return route.fulfill({
        json: {
          vehicleCount: cards.length,
          dueSoon: 0,
          overdue: overdue ? 1 : 0,
          nextDue: overdue ? [due()] : [],
        },
      });
    }
    if (path === '/alerts') return route.fulfill({ json: overdue ? [due()] : [] });
    if (path === '/usages') {
      return route.fulfill({
        json: Object.entries(FEATURES).map(([usage, features]) => ({ usage, features })),
      });
    }
    if (path === '/vehicles') {
      return route.fulfill({ json: cards });
    }
    const id = /^\/vehicles\/([^/]+)$/.exec(path)?.[1];
    const sheet = id ? sheets.get(id) : undefined;
    if (id && sheet) return route.fulfill({ json: detailsOf(id, sheet) });
    // Listes d'un véhicule : schedules, maintenance, history, documents.
    return route.fulfill({ json: path.endsWith('/schedules') ? [scheduleOf(due())] : [] });
  };
  const scheduleOf = (state: ReturnType<typeof due>) => ({
    id: state.id,
    vehicleId: 'v1',
    type: 'BRAKES',
    title: state.title,
    description: null,
    intervalMonths: null,
    intervalKm: null,
    lastOn: null,
    lastKm: null,
    dueOn: state.dueOn,
    dueKm: null,
    leadDays: null,
    leadKm: null,
    recurring: false,
    active: true,
    state,
  });

  await page.route('**/api/v1/garage/**', respond);
  return requests;
}
