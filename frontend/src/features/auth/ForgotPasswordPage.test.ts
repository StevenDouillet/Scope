import { flushPromises } from '@vue/test-utils';
import { createPinia, setActivePinia } from 'pinia';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { setPlatformForTesting } from '@/platform/platformAdapter';
import { authApi } from '@/services/api/authApi';
import { mountAuthPage } from './authPageTestUtils';
import ForgotPasswordPage from './ForgotPasswordPage.vue';

describe('page « Mot de passe oublié »', () => {
  beforeEach(() => {
    setActivePinia(createPinia());
  });

  afterEach(() => {
    vi.restoreAllMocks();
    setPlatformForTesting(null);
  });

  it("reprend l'adresse saisie sur la page de connexion", async () => {
    const { wrapper } = await mountAuthPage(
      ForgotPasswordPage,
      '/forgot-password?email=a%40example.com',
    );

    expect((wrapper.find('input[type="email"]').element as HTMLInputElement).value).toBe(
      'a@example.com',
    );
  });

  it('envoie la demande puis affiche un message qui ne dit pas si le compte existe', async () => {
    const forgot = vi.spyOn(authApi, 'forgotPassword').mockResolvedValue(undefined);
    const { wrapper } = await mountAuthPage(ForgotPasswordPage, '/forgot-password');

    await wrapper.find('input[type="email"]').setValue('steven@example.com');
    await wrapper.find('form').trigger('submit');
    await flushPromises();

    expect(forgot).toHaveBeenCalledWith('steven@example.com');
    expect(wrapper.text()).toContain('Si un compte existe pour steven@example.com');
  });

  it('refuse une adresse mal formée', async () => {
    const forgot = vi.spyOn(authApi, 'forgotPassword');
    const { wrapper } = await mountAuthPage(ForgotPasswordPage, '/forgot-password');

    await wrapper.find('input[type="email"]').setValue('steven');
    await wrapper.find('form').trigger('submit');

    expect(forgot).not.toHaveBeenCalled();
    expect(wrapper.find('[role="alert"]').text()).toBe('Saisis une adresse e-mail valide.');
  });
});
