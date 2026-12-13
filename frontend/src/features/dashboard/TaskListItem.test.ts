import { mount } from '@vue/test-utils';
import { describe, expect, it } from 'vitest';
import { aTask } from '@/features/tasks/testing';
import TaskListItem from './TaskListItem.vue';

describe('tâche de la vue d’ensemble', () => {
  it('affiche le statut cliquable et le cache une fois terminée', async () => {
    const wrapper = mount(TaskListItem, {
      props: { task: aTask({ status: 'WAITING' }), activeTag: null },
    });

    await wrapper.find('.item__status').trigger('click');
    expect(wrapper.find('.item__status').text()).toBe('En attente');
    expect(wrapper.emitted('nextStatus')).toHaveLength(1);

    await wrapper.setProps({ task: aTask({ status: 'DONE' }) });
    expect(wrapper.find('.item__status').exists()).toBe(false);
  });

  it('renomme au double-clic et valide avec Entrée', async () => {
    const wrapper = mount(TaskListItem, {
      props: { task: aTask({ title: 'Appeler' }), activeTag: null },
      attachTo: document.body,
    });

    await wrapper.find('.item__title').trigger('dblclick');
    await wrapper.find('.item__edit').setValue('Appeler la banque');
    await wrapper.find('.item__edit').trigger('keydown', { key: 'Enter' });

    expect(wrapper.emitted('rename')).toEqual([['Appeler la banque']]);
    wrapper.unmount();
  });
});
