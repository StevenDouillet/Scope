import { fileURLToPath, URL } from 'node:url';
import vue from '@vitejs/plugin-vue';
import { defineConfig, type HtmlTagDescriptor, type Plugin } from 'vite';

/**
 * Balises de l'application installable (PWA), ajoutées au site seulement : l'extension
 * n'a ni manifeste web ni icône d'écran d'accueil.
 */
function installableApp(): Plugin {
  const link = (rel: string, href: string): HtmlTagDescriptor => ({
    tag: 'link',
    attrs: { rel, href },
    injectTo: 'head',
  });
  const meta = (name: string, content: string): HtmlTagDescriptor => ({
    tag: 'meta',
    attrs: { name, content },
    injectTo: 'head',
  });
  return {
    name: 'scope-installable-app',
    transformIndexHtml: () => [
      link('manifest', '/manifest.webmanifest'),
      link('apple-touch-icon', '/icons/apple-touch-icon.png'),
      meta('mobile-web-app-capable', 'yes'),
      meta('apple-mobile-web-app-capable', 'yes'),
      meta('apple-mobile-web-app-title', 'Scope'),
      meta('apple-mobile-web-app-status-bar-style', 'black-translucent'),
    ],
  };
}

/**
 * Retarde le premier affichage jusqu'au script : le thème est choisi par lui, et la page
 * s'ouvrirait sinon un instant dans l'autre thème.
 */
function themeBeforePaint(): Plugin {
  return {
    name: 'scope-theme-before-paint',
    transformIndexHtml: {
      order: 'post',
      handler: (html) =>
        html.replace(
          '<script type="module" crossorigin',
          '<script type="module" blocking="render" crossorigin',
        ),
    },
  };
}

/**
 * Deux cibles à partir du même code (ADR 0005) :
 * - `web` (et le serveur de dev) : site statique servi par Caddy ;
 * - `extension` : même bundle, chemins relatifs et manifest MV3 copié depuis `extension/`.
 */
export default defineConfig(({ mode }) => {
  const isExtension = mode === 'extension';
  return {
    plugins: [vue(), themeBeforePaint(), ...(isExtension ? [] : [installableApp()])],
    base: isExtension ? './' : '/',
    publicDir: isExtension ? 'extension' : 'public',
    resolve: {
      alias: { '@': fileURLToPath(new URL('./src', import.meta.url)) },
    },
    build: {
      outDir: isExtension ? 'dist/extension' : 'dist/web',
      emptyOutDir: true,
      // Une extension MV3 interdit le code distant : tout est empaqueté.
      modulePreload: isExtension ? false : undefined,
    },
    server: {
      port: 5173,
      strictPort: true,
      proxy: { '/api': 'http://localhost:8080' },
    },
  };
});
