import { mount } from '@vue/test-utils';
import { createPinia, setActivePinia } from 'pinia';
import { beforeEach, describe, expect, it } from 'vitest';
import { createMemoryHistory, createRouter } from 'vue-router';
import { routes } from '@/router/routes';
import AppSidebar from './AppSidebar.vue';

async function mountSidebar(path = '/') {
  const router = createRouter({ history: createMemoryHistory(), routes });
  await router.push(path);
  await router.isReady();
  return mount(AppSidebar, { global: { plugins: [router] } });
}

describe('barre latérale', () => {
  beforeEach(() => {
    localStorage.clear();
    setActivePinia(createPinia());
  });

  it('affiche le nom du produit et les six pages dans l’ordre', async () => {
    const wrapper = await mountSidebar();

    expect(wrapper.find('.sidebar__brand').text()).toContain('Scope');
    expect(wrapper.findAll('.nav__label').map((label) => label.text())).toEqual([
      "Vue d'ensemble",
      'Météo',
      'Tâches',
      'Projets',
      'Emploi',
      'Raccourcis',
    ]);
  });

  it('met en évidence la page courante', async () => {
    const wrapper = await mountSidebar('/tasks');

    expect(wrapper.find('.nav__item--active').text()).toContain('Tâches');
  });

  it('se replie au clic et garde les libellés en infobulle', async () => {
    const wrapper = await mountSidebar();

    await wrapper.find('button[aria-expanded]').trigger('click');

    expect(wrapper.classes()).toContain('sidebar--collapsed');
    expect(wrapper.find('button[aria-expanded]').attributes('aria-expanded')).toBe('false');
    expect(wrapper.find('.nav__item').attributes('title')).toBe("Vue d'ensemble");
  });
});
