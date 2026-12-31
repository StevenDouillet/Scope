import { mount } from '@vue/test-utils';
import { createPinia, setActivePinia } from 'pinia';
import { beforeEach, describe, expect, it } from 'vitest';
import { nextTick } from 'vue';
import { createMemoryHistory, createRouter } from 'vue-router';
import { routes } from '@/router/routes';
import { useCountersStore } from '@/stores/counters';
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

  it('affiche le nom du produit et les neuf pages dans l’ordre', async () => {
    const wrapper = await mountSidebar();

    expect(wrapper.find('.sidebar__brand img').attributes('alt')).toBe('Scope');
    expect(wrapper.findAll('.nav__label').map((label) => label.text())).toEqual([
      "Vue d'ensemble",
      'Météo',
      'Calendrier',
      'Tâches',
      'Projets',
      'Emploi',
      'Mon Garage',
      'Énergie',
      'Raccourcis',
    ]);
  });

  it('ramène à la vue d’ensemble depuis le logo', async () => {
    const wrapper = await mountSidebar('/tasks');

    expect(wrapper.find('a.sidebar__brand').attributes('href')).toBe('/');
  });

  it('propose la page Réglages en bas de la barre', async () => {
    const wrapper = await mountSidebar('/settings');

    expect(wrapper.find('.sidebar__settings').text()).toContain('Réglages');
    expect(wrapper.find('.sidebar__settings').classes()).toContain('sidebar__toggle--active');
  });

  it('met en évidence la page courante', async () => {
    const wrapper = await mountSidebar('/tasks');

    expect(wrapper.find('.nav__item--active').text()).toContain('Tâches');
  });

  it('compte les alertes rouges du garage, ou les jaunes s’il n’y a pas de rouge', async () => {
    const wrapper = await mountSidebar();
    const garage = () => wrapper.find('a[href="/garage"]');
    expect(garage().find('.nav__count').exists()).toBe(false);

    useCountersStore().$patch({ garageOverdue: 1, garageDueSoon: 2 });
    await nextTick();

    expect(
      garage()
        .findAll('.nav__count')
        .map((count) => count.text()),
    ).toEqual(['1']);
    expect(garage().find('.nav__count--danger').exists()).toBe(true);

    useCountersStore().$patch({ garageOverdue: 0 });
    await nextTick();

    expect(
      garage()
        .findAll('.nav__count')
        .map((count) => count.text()),
    ).toEqual(['2']);
    expect(garage().find('.nav__count--warn').exists()).toBe(true);
  });

  it('se replie au clic et garde les libellés en infobulle', async () => {
    const wrapper = await mountSidebar();

    await wrapper.find('button[aria-expanded]').trigger('click');

    expect(wrapper.classes()).toContain('sidebar--collapsed');
    expect(wrapper.find('button[aria-expanded]').attributes('aria-expanded')).toBe('false');
    expect(wrapper.find('.nav__item').attributes('title')).toBe("Vue d'ensemble");
  });
});
