import { mount } from '@vue/test-utils';
import { createPinia, setActivePinia } from 'pinia';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import { useSessionStore } from '@/stores/session';
import LoginPage from './LoginPage.vue';

describe('page de connexion', () => {
  beforeEach(() => {
    setActivePinia(createPinia());
  });

  it('affiche Scope et le bouton Google', () => {
    const wrapper = mount(LoginPage);

    expect(wrapper.find('.login__brand img').attributes('alt')).toBe('Scope');
    expect(wrapper.find('button').text()).toBe('Se connecter avec Google');
  });

  it("affiche l'erreur de la session", async () => {
    const wrapper = mount(LoginPage);
    const session = useSessionStore();
    Object.defineProperty(session, 'isGoogleConfigured', { value: true });
    session.error = 'Compte non autorisé';
    await wrapper.vm.$nextTick();

    expect(wrapper.find('[role="alert"]').exists()).toBe(true);
  });

  it('lance la connexion au clic quand Google est configuré', async () => {
    const session = useSessionStore();
    Object.defineProperty(session, 'isGoogleConfigured', { value: true });
    const signIn = vi.spyOn(session, 'signInWithGoogle').mockResolvedValue();
    const wrapper = mount(LoginPage);

    await wrapper.find('button').trigger('click');

    expect(signIn).toHaveBeenCalled();
  });
});
