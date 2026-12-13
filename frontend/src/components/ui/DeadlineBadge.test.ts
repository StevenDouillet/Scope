import { mount } from '@vue/test-utils';
import { describe, expect, it } from 'vitest';
import DeadlineBadge from './DeadlineBadge.vue';

const now = new Date(2026, 11, 14, 9, 0);

describe('badge de deadline', () => {
  it('affiche le libellé et la date complète en infobulle', () => {
    const wrapper = mount(DeadlineBadge, { props: { deadline: '2026-12-15', now } });

    expect(wrapper.text()).toBe('Demain');
    expect(wrapper.attributes('title')).toBe('Deadline : mardi 15 décembre 2026');
  });

  it('passe en alerte pleine quand l’échéance est dépassée', () => {
    const wrapper = mount(DeadlineBadge, { props: { deadline: '2026-12-10', now } });

    expect(wrapper.classes()).toContain('deadline--overdue');
  });

  it('se grise pour un élément terminé', () => {
    const wrapper = mount(DeadlineBadge, { props: { deadline: '2026-12-10', now, muted: true } });

    expect(wrapper.classes()).toContain('deadline--muted');
  });
});
