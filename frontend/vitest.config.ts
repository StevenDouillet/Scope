import { defineConfig, mergeConfig } from 'vitest/config';
import viteConfig from './vite.config';

export default defineConfig((env) =>
  mergeConfig(viteConfig(env), {
    test: {
      // Les thèmes sont lus tels quels par leur test de contraste.
      css: { include: [/styles\/themes\//] },
      environment: 'jsdom',
      include: ['src/**/*.test.ts'],
      setupFiles: ['src/testSetup.ts'],
      restoreMocks: true,
    },
  }),
);
