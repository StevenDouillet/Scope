import { flushPromises } from '@vue/test-utils';
import { createPinia, setActivePinia } from 'pinia';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { setPlatformForTesting } from '@/platform/platformAdapter';
import { authApi, type TokenResponse } from '@/services/api/authApi';
import { useSessionStore } from '@/stores/session';
import { mountAuthPage, problem } from './authPageTestUtils';
import ResetPasswordPage from './ResetPasswordPage.vue';

const TOKENS: TokenResponse = {
  accessToken: 'access',
  tokenType: 'Bearer',
  accessTokenExpiresAt: '2026-12-14T10:15:00Z',
  refreshToken: 'refresh',
  refreshTokenExpiresAt: '2027-01-13T10:00:00Z',
};

describe('page « Nouveau mot de passe »', () => {
  beforeEach(() => {
    setActivePinia(createPinia());
  });

  afterEach(() => {
    vi.restoreAllMocks();
    setPlatformForTesting(null);
  });

  async function submit(path: string, password: string) {
    const page = await mountAuthPage(ResetPasswordPage, path);
    await page.wrapper.find('input[autocomplete="new-password"]').setValue(password);
    await page.wrapper.find('form').trigger('submit');
    await flushPromises();
    return page;
  }

  it('demande un nouveau lien quand le jeton manque', async () => {
    const { wrapper } = await mountAuthPage(ResetPasswordPage, '/reset-password');

    expect(wrapper.find('h1').text()).toBe('Lien expiré');
    expect(wrapper.find('a[href*="forgot-password"]').exists()).toBe(true);
  });

  it('enregistre le mot de passe, ouvre la session et affiche la vue d’ensemble', async () => {
    const reset = vi.spyOn(authApi, 'resetPassword').mockResolvedValue(TOKENS);
    const start = vi.spyOn(useSessionStore(), 'startSession').mockResolvedValue();

    const { router } = await submit('/reset-password?token=abc', 'nouveau mot de passe');

    expect(reset).toHaveBeenCalledWith('abc', 'nouveau mot de passe');
    expect(start).toHaveBeenCalledWith(TOKENS);
    // La vue d’ensemble est chargée à la demande : plus d’une seconde sur une machine occupée.
    await vi.waitFor(() => {
      expect(router.currentRoute.value.path).toBe('/');
    }, 4000);
  });

  it('bascule sur « Lien expiré » si le serveur refuse le lien', async () => {
    vi.spyOn(authApi, 'resetPassword').mockRejectedValue(problem(400, 'invalid-link'));

    const { wrapper } = await submit('/reset-password?token=vieux', 'nouveau mot de passe');

    expect(wrapper.find('h1').text()).toBe('Lien expiré');
  });
});
