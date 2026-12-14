import { flushPromises } from '@vue/test-utils';
import { createPinia, setActivePinia } from 'pinia';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { setPlatformForTesting } from '@/platform/platformAdapter';
import { authApi } from '@/services/api/authApi';
import { mountAuthPage, problem } from './authPageTestUtils';
import RegisterPage from './RegisterPage.vue';

describe("page d'inscription", () => {
  beforeEach(() => {
    setActivePinia(createPinia());
  });

  afterEach(() => {
    vi.restoreAllMocks();
    setPlatformForTesting(null);
  });

  async function submit(email: string, password: string) {
    const page = await mountAuthPage(RegisterPage, '/register');
    await page.wrapper.find('input[type="email"]').setValue(email);
    await page.wrapper.find('input[autocomplete="new-password"]').setValue(password);
    await page.wrapper.find('form').trigger('submit');
    await flushPromises();
    return page;
  }

  it('refuse un mot de passe de moins de 10 caractères sans appeler le serveur', async () => {
    const register = vi.spyOn(authApi, 'register');

    const { wrapper } = await submit('steven@example.com', 'court');

    expect(register).not.toHaveBeenCalled();
    expect(wrapper.find('[role="alert"]').text()).toBe(
      "Choisis un mot de passe d'au moins 10 caractères.",
    );
  });

  it("crée le compte dans la langue courante puis invite à ouvrir l'e-mail", async () => {
    const register = vi.spyOn(authApi, 'register').mockResolvedValue(undefined);

    const { wrapper } = await submit(' steven@example.com ', 'un mot de passe');

    expect(register).toHaveBeenCalledWith('steven@example.com', 'un mot de passe', 'fr');
    expect(wrapper.find('h1').text()).toBe('Vérifie ta boîte mail');
    expect(wrapper.text()).toContain('steven@example.com');
  });

  it('renvoie le lien depuis l’écran de confirmation', async () => {
    vi.spyOn(authApi, 'register').mockResolvedValue(undefined);
    const resend = vi.spyOn(authApi, 'resendVerification').mockResolvedValue(undefined);
    const { wrapper } = await submit('steven@example.com', 'un mot de passe');

    await wrapper.find('.auth__secondary').trigger('click');
    await flushPromises();

    expect(resend).toHaveBeenCalledWith('steven@example.com');
    expect(wrapper.find('[role="status"]').exists()).toBe(true);
  });

  it("signale un e-mail qui n'a pas pu partir", async () => {
    vi.spyOn(authApi, 'register').mockRejectedValue(problem(503, 'mail-unavailable'));

    const { wrapper } = await submit('steven@example.com', 'un mot de passe');

    expect(wrapper.find('[role="alert"]').text()).toBe(
      "L'e-mail n'a pas pu être envoyé. Réessaie dans quelques minutes.",
    );
  });
});
