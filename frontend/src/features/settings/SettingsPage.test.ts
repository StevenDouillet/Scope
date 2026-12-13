import { flushPromises, mount } from '@vue/test-utils';
import { createPinia, setActivePinia } from 'pinia';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import { setLocale } from '@/i18n';
import { authApi, type MeResponse } from '@/services/api/authApi';
import { useSessionStore } from '@/stores/session';
import { useToastStore } from '@/stores/toast';
import SettingsPage from './SettingsPage.vue';

const profile = (changes: Partial<MeResponse> = {}): MeResponse => ({
  id: 'u1',
  email: 'steven@example.com',
  firstName: 'Steven',
  displayName: null,
  language: 'fr',
  ...changes,
});

function mountWith(user: MeResponse) {
  const session = useSessionStore();
  session.user = user;
  return mount(SettingsPage);
}

describe('page Réglages', () => {
  beforeEach(() => {
    setActivePinia(createPinia());
    setLocale('fr');
  });

  it('part d’un nom vide', () => {
    const wrapper = mountWith(profile());

    expect(wrapper.find('input').element.value).toBe('');
    expect(wrapper.find('button[type="submit"]').attributes('disabled')).toBeDefined();
  });

  it('enregistre le nom et la langue choisis', async () => {
    const update = vi
      .spyOn(authApi, 'updateSettings')
      .mockResolvedValue(profile({ displayName: 'Steve', language: 'en' }));
    const wrapper = mountWith(profile());

    await wrapper.find('input').setValue('  Steve ');
    await wrapper.findAll('[role="tab"]')[1]?.trigger('click');
    await wrapper.find('form').trigger('submit');
    await flushPromises();

    expect(update).toHaveBeenCalledWith({ displayName: 'Steve', language: 'en' });
    expect(useToastStore().message).toBe('Settings saved');
    setLocale('fr');
  });

  it('affiche l’erreur si l’enregistrement échoue', async () => {
    vi.spyOn(authApi, 'updateSettings').mockRejectedValue(new Error('panne'));
    const wrapper = mountWith(profile());

    await wrapper.find('input').setValue('Steve');
    await wrapper.find('form').trigger('submit');
    await flushPromises();

    expect(wrapper.find('[role="alert"]').text()).toBe(
      "La modification n'a pas pu être enregistrée.",
    );
  });
});
