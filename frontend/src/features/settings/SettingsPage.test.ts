import { flushPromises, mount, type DOMWrapper } from '@vue/test-utils';
import { createPinia, setActivePinia } from 'pinia';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { setLocale } from '@/i18n';
import { authApi, type MeResponse } from '@/services/api/authApi';
import { useSessionStore } from '@/stores/session';
import { useToastStore } from '@/stores/toast';
import { setTheme } from '@/theme';
import SettingsPage from './SettingsPage.vue';

const profile = (changes: Partial<MeResponse> = {}): MeResponse => ({
  id: 'u1',
  email: 'steven@example.com',
  firstName: 'Steven',
  displayName: null,
  language: 'fr',
  theme: 'MIDNIGHT',
  themeStyles: {},
  ...changes,
});

function mountWith(user: MeResponse) {
  const session = useSessionStore();
  session.user = user;
  return mount(SettingsPage);
}

/** Frappe sans quitter le champ : `setValue` déclencherait aussi `change`. */
async function type(input: DOMWrapper<HTMLInputElement>, value: string): Promise<void> {
  input.element.value = value;
  await input.trigger('input');
}

describe('page Réglages', () => {
  beforeEach(() => {
    setActivePinia(createPinia());
    setLocale('fr');
  });

  afterEach(() => {
    vi.restoreAllMocks();
  });

  it('part d’un nom vide', () => {
    const wrapper = mountWith(profile());

    expect(wrapper.find('input').element.value).toBe('');
    expect(wrapper.find('button[type="submit"]').exists()).toBe(false);
  });

  it('enregistre le nom en quittant le champ, sans espaces autour', async () => {
    const update = vi
      .spyOn(authApi, 'updateSettings')
      .mockResolvedValue(profile({ displayName: 'Steve' }));
    const wrapper = mountWith(profile());

    await wrapper.find('input').setValue('  Steve ');
    await wrapper.find('input').trigger('change');
    await flushPromises();

    expect(update).toHaveBeenCalledExactlyOnceWith({
      displayName: 'Steve',
      language: 'fr',
      theme: 'MIDNIGHT',
    });
    expect(useToastStore().message).toBe('Réglages enregistrés');
  });

  it('enregistre le nom après une pause de frappe', async () => {
    vi.useFakeTimers();
    const update = vi
      .spyOn(authApi, 'updateSettings')
      .mockResolvedValue(profile({ displayName: 'Steve' }));
    const wrapper = mountWith(profile());

    await type(wrapper.find('input'), 'Ste');
    await vi.advanceTimersByTimeAsync(300);
    await type(wrapper.find('input'), 'Steve');
    expect(update).not.toHaveBeenCalled();
    await vi.advanceTimersByTimeAsync(800);

    expect(update).toHaveBeenCalledExactlyOnceWith({
      displayName: 'Steve',
      language: 'fr',
      theme: 'MIDNIGHT',
    });
    vi.useRealTimers();
  });

  it('enregistre la langue dès le clic', async () => {
    const update = vi
      .spyOn(authApi, 'updateSettings')
      .mockResolvedValue(profile({ language: 'en' }));
    const wrapper = mountWith(profile());

    await wrapper.findAll('[role="tab"]')[1]?.trigger('click');
    await flushPromises();

    expect(update).toHaveBeenCalledExactlyOnceWith({
      displayName: '',
      language: 'en',
      theme: 'MIDNIGHT',
    });
    expect(useToastStore().message).toBe('Settings saved');
    setLocale('fr');
  });

  it('enregistre le thème dès le clic et l’applique', async () => {
    const update = vi
      .spyOn(authApi, 'updateSettings')
      .mockResolvedValue(profile({ theme: 'GARDEN' }));
    const wrapper = mountWith(profile());

    await wrapper.find('input[value="GARDEN"]').setValue(true);
    await flushPromises();

    expect(update).toHaveBeenCalledExactlyOnceWith({
      displayName: '',
      language: 'fr',
      theme: 'GARDEN',
    });
    expect(document.documentElement.dataset.theme).toBe('garden');
    setTheme('MIDNIGHT');
  });

  it('garde ce qui est tapé pendant un enregistrement et l’envoie ensuite', async () => {
    let answer: (user: MeResponse) => void = () => undefined;
    const update = vi
      .spyOn(authApi, 'updateSettings')
      .mockImplementationOnce(() => new Promise((resolve) => (answer = resolve)))
      .mockResolvedValue(profile({ displayName: 'Steven' }));
    const wrapper = mountWith(profile());
    const input = wrapper.find('input');

    await input.setValue('Steve');
    await input.trigger('change');
    await type(input, 'Steven');
    answer(profile({ displayName: 'Steve' }));
    await flushPromises();

    expect(input.element.value).toBe('Steven');
    expect(update).toHaveBeenLastCalledWith({
      displayName: 'Steven',
      language: 'fr',
      theme: 'MIDNIGHT',
    });
  });

  it('affiche l’erreur si l’enregistrement échoue', async () => {
    vi.spyOn(authApi, 'updateSettings').mockRejectedValue(new Error('panne'));
    const wrapper = mountWith(profile());

    await wrapper.find('input').setValue('Steve');
    await wrapper.find('input').trigger('change');
    await flushPromises();

    expect(wrapper.find('[role="alert"]').text()).toBe(
      "La modification n'a pas pu être enregistrée.",
    );
  });
});
