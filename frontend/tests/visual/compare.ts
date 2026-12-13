import { mkdirSync, writeFileSync } from 'node:fs';
import { dirname } from 'node:path';
import { expect, type Browser, type Page, type TestInfo } from '@playwright/test';
import { installFakeApi } from '../e2e/fakeApi';
import { signIn } from '../e2e/session';
import { legacySyncData } from './legacyData';
import { openLegacy } from './legacyExtension';

interface PageToCompare {
  /** Nom de la capture de référence. */
  name: string;
  legacyHash: string;
  scopePath: string;
  /** Sélecteur et nombre d'éléments attendus une fois la page chargée. */
  ready: { selector: string; count: number };
  scopeReady?: { selector: string; count: number };
  /** Cache local identique des deux côtés (relevé météo), clé Homebase → clé Scope. */
  localCache?: { legacyKey: string; scopeKey: string; value: unknown }[];
  /** CSS propre à la page, ajouté côté Homebase pour reproduire un écart validé. */
  legacyStyle?: string;
}

/**
 * Écarts visuels demandés par l'utilisateur (matrice, E-08), reproduits sur
 * Homebase avant la capture : la comparaison continue de vérifier tout le reste.
 */
const VALIDATED_DEVIATIONS = `
  input::placeholder, textarea::placeholder { color: #2b394c; opacity: 1; }
  input[type='checkbox']::before { width: 10px; height: 10px; }
`;

/**
 * Capture la zone de contenu de l'ancienne extension puis celle de Scope avec
 * les mêmes données, et vérifie qu'elles se superposent au pixel près (même
 * navigateur des deux côtés, donc aucun écart d'antialiasing attendu).
 */
export async function compareWithLegacy(
  browser: Browser,
  page: Page,
  testInfo: TestInfo,
  target: PageToCompare,
): Promise<void> {
  const legacy = await browser.newPage({ locale: 'fr-FR', viewport: { width: 1440, height: 900 } });
  const cache = target.localCache ?? [];
  await openLegacy(
    legacy,
    legacySyncData(),
    target.legacyHash,
    Object.fromEntries(cache.map((entry) => [entry.legacyKey, entry.value])),
  );
  await expect(legacy.locator(target.ready.selector)).toHaveCount(target.ready.count);
  await legacy.addStyleTag({ content: VALIDATED_DEVIATIONS + (target.legacyStyle ?? '') });
  await legacy.mouse.move(0, 0);
  const reference = await legacy.locator('main').screenshot({ animations: 'disabled' });
  await legacy.close();

  const snapshot = testInfo.snapshotPath(`${target.name}.png`);
  mkdirSync(dirname(snapshot), { recursive: true });
  writeFileSync(snapshot, reference);

  await page.addInitScript(
    (entries) => {
      for (const [key, value] of entries) localStorage.setItem(key, JSON.stringify(value));
    },
    cache.map((entry) => [entry.scopeKey, entry.value] as const),
  );
  await signIn(page);
  await installFakeApi(page);
  await page.goto(target.scopePath);
  const scopeReady = target.scopeReady ?? target.ready;
  await expect(page.locator(scopeReady.selector)).toHaveCount(scopeReady.count);
  await page.mouse.move(0, 0);

  expect(await page.locator('main').screenshot({ animations: 'disabled' })).toMatchSnapshot(
    `${target.name}.png`,
    // Seuil de couleur bas : les bordures du thème sombre sont peu contrastées
    // et passeraient sous le seuil par défaut (0.2).
    { threshold: 0.02, maxDiffPixels: 0 },
  );
}
