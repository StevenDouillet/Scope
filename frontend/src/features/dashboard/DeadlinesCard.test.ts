import { mount } from '@vue/test-utils';
import { describe, expect, it } from 'vitest';
import DeadlinesCard from './DeadlinesCard.vue';

describe('carte des deadlines', () => {
  it('résume les échéances et ouvre l’élément au clic', async () => {
    const wrapper = mount(DeadlinesCard, {
      props: {
        entries: [
          { type: 'PROJECT', id: 'p1', title: 'Portfolio', deadline: '2026-12-10', days: -4 },
          {
            type: 'JOB_APPLICATION',
            id: 'j1',
            title: 'Acme · Dev',
            deadline: '2026-12-20',
            days: 6,
          },
        ],
      },
    });

    expect(wrapper.text()).toContain("2 échéances à moins d'un mois · 1 en retard");
    await wrapper.findAll('.deadlines__item')[1]?.trigger('click');
    expect(wrapper.emitted('open')).toEqual([['JOB_APPLICATION', 'j1']]);
  });

  it('invite à ajouter une deadline quand il n’y en a pas', () => {
    const wrapper = mount(DeadlinesCard, { props: { entries: [] } });

    expect(wrapper.text()).toContain("Rien d'urgent dans les 30 prochains jours");
    expect(wrapper.text()).toContain("Ajoute une deadline depuis le bouton ✎ d'une carte.");
  });
});
