/**
 * Génère la favicon, les icônes de l'extension et celles de l'application installable
 * (PWA) à partir du losange de Scope (`src/assets/brand/scope-mark.svg`), rendu par le
 * Chromium de Playwright.
 *
 * Usage : `npm run icons` après toute retouche du logo.
 *
 * Produit :
 * - `public/favicon.svg` et `public/favicon.png` (32 px) pour le site ;
 * - `public/icons/` : icônes de l'application installée, sur le fond sombre de Scope
 *   (192 et 512 px, 512 px « maskable » avec marge de sécurité, 180 px pour iOS) ;
 * - `extension/favicon.svg`, `extension/favicon.png` et `extension/icon/{16..128}.png`.
 */
import { copyFileSync, mkdirSync, readFileSync } from 'node:fs';
import { fileURLToPath } from 'node:url';
import { chromium } from '@playwright/test';

const root = (path) => fileURLToPath(new URL(`../${path}`, import.meta.url));
const SOURCE = root('src/assets/brand/scope-mark.svg');
const EXTENSION_SIZES = [16, 32, 48, 96, 128];
/** Fond des icônes d'application : `--color-background` du thème sombre. */
const APP_BACKGROUND = '#0b1019';

const svg = readFileSync(SOURCE, 'utf8');
const sized = (size) => svg.replace('width="100" height="100"', `width="${size}" height="${size}"`);
const browser = await chromium.launch();
try {
  const page = await browser.newPage();
  const render = async (size, path) => {
    await page.setViewportSize({ width: size, height: size });
    await page.setContent(`<body style="margin:0">${sized(size)}</body>`);
    await page.locator('svg').screenshot({ path, omitBackground: true });
  };
  /**
   * Icône carrée opaque : le losange occupe `ratio` du côté, centré sur le fond sombre.
   * Les icônes « maskable » gardent le logo dans le cercle central de 80 %.
   */
  const renderApp = async (size, ratio, path) => {
    const mark = Math.round(size * ratio);
    await page.setViewportSize({ width: size, height: size });
    await page.setContent(
      `<body style="margin:0"><div id="icon" style="width:${size}px;height:${size}px;display:grid;place-items:center;background:${APP_BACKGROUND}">${sized(mark)}</div></body>`,
    );
    await page.locator('#icon').screenshot({ path });
  };

  await render(32, root('public/favicon.png'));
  await render(32, root('extension/favicon.png'));
  for (const size of EXTENSION_SIZES) await render(size, root(`extension/icon/${size}.png`));

  mkdirSync(root('public/icons'), { recursive: true });
  await renderApp(192, 0.78, root('public/icons/192.png'));
  await renderApp(512, 0.78, root('public/icons/512.png'));
  await renderApp(512, 0.6, root('public/icons/maskable-512.png'));
  await renderApp(180, 0.72, root('public/icons/apple-touch-icon.png'));
} finally {
  await browser.close();
}

copyFileSync(SOURCE, root('public/favicon.svg'));
copyFileSync(SOURCE, root('extension/favicon.svg'));
console.log('Favicon et icônes régénérées depuis src/assets/brand/scope-mark.svg');
