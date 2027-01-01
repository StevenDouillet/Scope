import { createPinia, setActivePinia } from 'pinia';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { createMemoryHistory, createRouter } from 'vue-router';
import { setPlatformForTesting } from '@/platform/platformAdapter';
import { authApi } from '@/services/api/authApi';
import { modulesApi } from '@/services/api/modulesApi';
import { useSessionStore } from '@/stores/session';
import { installAuthGuard, redirectTarget } from './guards';
import { routes } from './routes';

function createTestRouter() {
  const router = createRouter({ history: createMemoryHistory(), routes });
  installAuthGuard(router);
  return router;
}

describe('garde d’authentification', () => {
  beforeEach(() => {
    setActivePinia(createPinia());
    setPlatformForTesting(null);
    vi.spyOn(authApi, 'options').mockResolvedValue({ google: true, password: true });
  });

  afterEach(() => {
    vi.restoreAllMocks();
  });

  it('renvoie vers la connexion les pages de compte par e-mail quand ils sont fermés', async () => {
    vi.spyOn(authApi, 'options').mockResolvedValue({ google: true, password: false });
    const session = useSessionStore();
    await session.initialize(null).catch(() => undefined);
    session.status = 'anonymous';
    const router = createTestRouter();

    for (const path of [
      '/register',
      '/forgot-password',
      '/verify-email?token=a',
      '/reset-password?token=a',
    ]) {
      await router.push(path);
      expect(router.currentRoute.value.name).toBe('login');
    }
  });

  it('renvoie vers la vue d’ensemble les pages d’un module désactivé', async () => {
    vi.spyOn(modulesApi, 'list').mockResolvedValue([{ id: 'GARAGE', enabled: false }]);
    const session = useSessionStore();
    await session.initialize(null).catch(() => undefined);
    session.status = 'authenticated';
    session.user = {
      id: 'u1',
      email: 'a@example.com',
      firstName: null,
      displayName: null,
      language: 'fr',
      theme: 'MIDNIGHT',
      themeStyles: {},
    };
    const router = createTestRouter();

    await router.push('/garage/v1');
    expect(router.currentRoute.value.name).toBe('overview');
    await router.push('/settings');
    expect(router.currentRoute.value.name).toBe('settings');
  });

  it('envoie vers /login en mémorisant la page demandée', async () => {
    const session = useSessionStore();
    session.status = 'anonymous';
    await session.initialize(null).catch(() => undefined);
    session.status = 'anonymous';
    const router = createTestRouter();

    await router.push('/tasks');

    expect(router.currentRoute.value.name).toBe('login');
    expect(router.currentRoute.value.query.redirect).toBe('/tasks');
  });

  it('renvoie une personne connectée vers la page demandée', async () => {
    const session = useSessionStore();
    await session.initialize(null).catch(() => undefined);
    session.status = 'authenticated';
    const router = createTestRouter();

    await router.push('/login?redirect=/projects');

    expect(router.currentRoute.value.path).toBe('/projects');
  });

  it('laisse un visiteur ouvrir les pages de compte', async () => {
    const session = useSessionStore();
    await session.initialize(null).catch(() => undefined);
    session.status = 'anonymous';
    const router = createTestRouter();

    for (const path of [
      '/register',
      '/forgot-password',
      '/verify-email?token=a',
      '/reset-password?token=a',
    ]) {
      await router.push(path);
      expect(router.currentRoute.value.fullPath).toBe(path);
    }
  });

  it('renvoie une personne connectée qui ouvre l’inscription vers l’application', async () => {
    const session = useSessionStore();
    await session.initialize(null).catch(() => undefined);
    session.status = 'authenticated';
    const router = createTestRouter();

    await router.push('/register');

    expect(router.currentRoute.value.path).toBe('/');
  });

  it('laisse une personne connectée ouvrir un lien de réinitialisation', async () => {
    const session = useSessionStore();
    await session.initialize(null).catch(() => undefined);
    session.status = 'authenticated';
    const router = createTestRouter();

    await router.push('/reset-password?token=a');

    expect(router.currentRoute.value.path).toBe('/reset-password');
  });

  it('refuse une redirection vers un autre site', async () => {
    const session = useSessionStore();
    await session.initialize(null).catch(() => undefined);
    session.status = 'authenticated';
    const router = createTestRouter();

    await router.push('/login?redirect=https://evil.example');

    expect(router.currentRoute.value.path).toBe('/');
  });

  it('refuse une redirection vers un autre site écrite //site', () => {
    expect(redirectTarget('//evil.example')).toBe('/');
    expect(redirectTarget('/tasks')).toBe('/tasks');
    expect(redirectTarget(undefined)).toBe('/');
  });
});
