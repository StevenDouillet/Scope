import { flushPromises } from '@vue/test-utils';
import { createPinia, setActivePinia } from 'pinia';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { setPlatformForTesting } from '@/platform/platformAdapter';
import { authApi, type TokenResponse } from '@/services/api/authApi';
import { useSessionStore } from '@/stores/session';
import { mountAuthPage, problem } from './authPageTestUtils';
import VerifyEmailPage from './VerifyEmailPage.vue';

const TOKENS: TokenResponse = {
  accessToken: 'access',
  tokenType: 'Bearer',
  accessTokenExpiresAt: '2026-12-14T10:15:00Z',
  refreshToken: 'refresh',
  refreshTokenExpiresAt: '2027-01-13T10:00:00Z',
};

describe("page de confirmation de l'adresse", () => {
  beforeEach(() => {
    setActivePinia(createPinia());
  });

  afterEach(() => {
    vi.restoreAllMocks();
    setPlatformForTesting(null);
  });

  it('confirme l’adresse, ouvre la session et affiche la vue d’ensemble', async () => {
    const verify = vi.spyOn(authApi, 'verifyEmail').mockResolvedValue(TOKENS);
    const start = vi.spyOn(useSessionStore(), 'startSession').mockResolvedValue();

    const { router } = await mountAuthPage(VerifyEmailPage, '/verify-email?token=abc');
    await flushPromises();

    expect(verify).toHaveBeenCalledWith('abc');
    expect(start).toHaveBeenCalledWith(TOKENS);
    // La vue d’ensemble est chargée à la demande : plus d’une seconde sur une machine occupée.
    await vi.waitFor(() => {
      expect(router.currentRoute.value.path).toBe('/');
    }, 4000);
  });

  it('propose de renvoyer un lien quand celui-ci a expiré', async () => {
    vi.spyOn(authApi, 'verifyEmail').mockRejectedValue(problem(400, 'invalid-link'));
    const resend = vi.spyOn(authApi, 'resendVerification').mockResolvedValue(undefined);
    const { wrapper } = await mountAuthPage(VerifyEmailPage, '/verify-email?token=vieux');
    await flushPromises();

    expect(wrapper.find('h1').text()).toBe('Lien expiré');
    await wrapper.find('input[type="email"]').setValue('steven@example.com');
    await wrapper.find('form').trigger('submit');
    await flushPromises();

    expect(resend).toHaveBeenCalledWith('steven@example.com');
    expect(wrapper.find('[role="status"]').text()).toBe(
      'Si cette adresse attend une confirmation, un nouveau lien vient de partir.',
    );
  });
});
