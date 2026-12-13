/**
 * Génère la favicon et les icônes de l'extension à partir du losange de Scope
 * (`src/assets/brand/scope-mark.svg`), rendu par le Chromium de Playwright.
 *
 * Usage : `npm run icons` après toute retouche du logo.
 *
 * Produit :
 * - `public/favicon.svg` et `public/favicon.png` (32 px) pour le site ;
 * - `extension/favicon.svg`, `extension/favicon.png` et `extension/icon/{16..128}.png`.
 */
import { copyFileSync, readFileSync } from 'node:fs';
import { fileURLToPath } from 'node:url';
import { chromium } from '@playwright/test';

const root = (path) => fileURLToPath(new URL(`../${path}`, import.meta.url));
const SOURCE = root('src/assets/brand/scope-mark.svg');
const EXTENSION_SIZES = [16, 32, 48, 96, 128];

const svg = readFileSync(SOURCE, 'utf8');
const browser = await chromium.launch();
try {
  const page = await browser.newPage();
  const render = async (size, path) => {
    await page.setViewportSize({ width: size, height: size });
    await page.setContent(
      `<body style="margin:0">${svg.replace('width="100" height="100"', `width="${size}" height="${size}"`)}</body>`,
    );
    await page.locator('svg').screenshot({ path, omitBackground: true });
  };

  await render(32, root('public/favicon.png'));
  await render(32, root('extension/favicon.png'));
  for (const size of EXTENSION_SIZES) await render(size, root(`extension/icon/${size}.png`));
} finally {
  await browser.close();
}

copyFileSync(SOURCE, root('public/favicon.svg'));
copyFileSync(SOURCE, root('extension/favicon.svg'));
console.log('Favicon et icônes régénérées depuis src/assets/brand/scope-mark.svg');
