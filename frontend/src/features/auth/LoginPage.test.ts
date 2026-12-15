import { flushPromises } from '@vue/test-utils';
import { createPinia, setActivePinia } from 'pinia';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { setPlatformForTesting } from '@/platform/platformAdapter';
import { authApi } from '@/services/api/authApi';
import { useSessionStore } from '@/stores/session';
import { mountAuthPage, problem } from './authPageTestUtils';
import LoginPage from './LoginPage.vue';

describe('page de connexion', () => {
  beforeEach(() => {
    setActivePinia(createPinia());
    vi.spyOn(authApi, 'options').mockResolvedValue({ google: true, password: true });
  });

  afterEach(() => {
    vi.restoreAllMocks();
    setPlatformForTesting(null);
  });

  async function fillAndSubmit(wrapper: Awaited<ReturnType<typeof mountAuthPage>>['wrapper']) {
    await wrapper.find('input[type="email"]').setValue('steven@example.com');
    await wrapper.find('input[autocomplete="current-password"]').setValue('un mot de passe');
    await wrapper.find('form').trigger('submit');
    await flushPromises();
  }

  it('ne propose que Google quand les comptes par e-mail sont fermés', async () => {
    vi.spyOn(authApi, 'options').mockResolvedValue({ google: true, password: false });

    const { wrapper } = await mountAuthPage(LoginPage, '/login');

    expect(wrapper.find('.auth__google').exists()).toBe(true);
    expect(wrapper.find('form').exists()).toBe(false);
    expect(wrapper.find('a[href*="register"]').exists()).toBe(false);
  });

  it('garde le formulaire si le serveur ne répond pas à la question', async () => {
    vi.spyOn(authApi, 'options').mockRejectedValue(new Error('réseau'));

    const { wrapper } = await mountAuthPage(LoginPage, '/login');

    expect(wrapper.find('form').exists()).toBe(true);
  });

  it('affiche Scope et le bouton Google', async () => {
    const { wrapper } = await mountAuthPage(LoginPage, '/login');

    expect(wrapper.find('.auth__brand img').attributes('alt')).toBe('Scope');
    expect(wrapper.find('.auth__google').text()).toBe('Se connecter avec Google');
  });

  it("affiche l'erreur de la connexion Google", async () => {
    const session = useSessionStore();
    Object.defineProperty(session, 'isGoogleConfigured', { value: true });
    const { wrapper } = await mountAuthPage(LoginPage, '/login');
    session.error = 'La connexion Google a échoué.';
    await flushPromises();

    expect(wrapper.find('[role="alert"]').text()).toBe('La connexion Google a échoué.');
  });

  it('lance la connexion Google au clic quand elle est configurée', async () => {
    const session = useSessionStore();
    Object.defineProperty(session, 'isGoogleConfigured', { value: true });
    const signIn = vi.spyOn(session, 'signInWithGoogle').mockResolvedValue();
    const { wrapper } = await mountAuthPage(LoginPage, '/login');

    await wrapper.find('.auth__google').trigger('click');

    expect(signIn).toHaveBeenCalled();
  });

  it('se connecte par mot de passe puis revient à la page demandée', async () => {
    const session = useSessionStore();
    const signIn = vi.spyOn(session, 'signInWithPassword').mockImplementation(() => {
      session.status = 'authenticated';
      return Promise.resolve();
    });
    const { wrapper, router } = await mountAuthPage(LoginPage, '/login?redirect=/projects');

    await fillAndSubmit(wrapper);

    expect(signIn).toHaveBeenCalledWith('steven@example.com', 'un mot de passe', true);
    // La page demandée se charge à la demande : on attend la fin de la navigation.
    await vi.waitFor(() => {
      expect(router.currentRoute.value.path).toBe('/projects');
    });
  });

  it("n'appelle pas le serveur si un champ est vide", async () => {
    const session = useSessionStore();
    const signIn = vi.spyOn(session, 'signInWithPassword');
    const { wrapper } = await mountAuthPage(LoginPage, '/login');

    await wrapper.find('form').trigger('submit');

    expect(signIn).not.toHaveBeenCalled();
    expect(wrapper.find('[role="alert"]').text()).toBe('Saisis ton adresse et ton mot de passe.');
  });

  it('affiche un message traduit pour des identifiants invalides', async () => {
    vi.spyOn(useSessionStore(), 'signInWithPassword').mockRejectedValue(
      problem(401, 'invalid-credentials'),
    );
    const { wrapper } = await mountAuthPage(LoginPage, '/login');

    await fillAndSubmit(wrapper);

    expect(wrapper.find('[role="alert"]').text()).toBe('E-mail ou mot de passe incorrect.');
  });

  it('propose de renvoyer le lien si l’adresse n’est pas confirmée', async () => {
    vi.spyOn(useSessionStore(), 'signInWithPassword').mockRejectedValue(
      problem(403, 'email-not-verified'),
    );
    const resend = vi.spyOn(authApi, 'resendVerification').mockResolvedValue(undefined);
    const { wrapper } = await mountAuthPage(LoginPage, '/login');
    await fillAndSubmit(wrapper);

    const button = wrapper.findAll('button').find((b) => b.text() === 'Renvoyer le lien');
    await button?.trigger('click');
    await flushPromises();

    expect(resend).toHaveBeenCalledWith('steven@example.com');
    expect(wrapper.find('[role="status"]').exists()).toBe(true);
  });

  it('passe l’adresse saisie à la page « Mot de passe oublié »', async () => {
    const { wrapper } = await mountAuthPage(LoginPage, '/login');

    await wrapper.find('input[type="email"]').setValue('steven@example.com');

    expect(wrapper.find('a[href*="forgot-password"]').attributes('href')).toContain(
      'email=steven@example.com',
    );
  });
});
