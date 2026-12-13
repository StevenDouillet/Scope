import { fileURLToPath, URL } from 'node:url';
import vue from '@vitejs/plugin-vue';
import { defineConfig } from 'vite';

/**
 * Deux cibles à partir du même code (ADR 0005) :
 * - `web` (et le serveur de dev) : site statique servi par Caddy ;
 * - `extension` : même bundle, chemins relatifs et manifest MV3 copié depuis `extension/`.
 */
export default defineConfig(({ mode }) => {
  const isExtension = mode === 'extension';
  return {
    plugins: [vue()],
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
