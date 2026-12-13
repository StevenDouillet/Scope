import { mount } from '@vue/test-utils';
import { describe, expect, it } from 'vitest';
import TaskCard from './TaskCard.vue';
import { aTask } from './testing';

describe('carte de tâche', () => {
  it('affiche deadline, priorité et étiquettes', () => {
    const wrapper = mount(TaskCard, {
      props: {
        task: aTask({
          priority: true,
          deadline: '2099-01-01',
          tags: [{ key: 'tt', label: 'TT' }],
        }),
        activeTag: 'tt',
      },
    });

    expect(wrapper.classes()).toEqual(expect.arrayContaining(['task--priority', 'task--dated']));
    expect(wrapper.find('.deadline').exists()).toBe(true);
    expect(wrapper.find('.tag.warn').text()).toBe('Prioritaire');
    expect(wrapper.find('.chip--active').text()).toBe('TT');
  });

  it('barre une tâche terminée', () => {
    const wrapper = mount(TaskCard, {
      props: { task: aTask({ status: 'DONE' }), activeTag: null },
    });

    expect(wrapper.classes()).toContain('task--done');
    expect(wrapper.find<HTMLInputElement>('input[type="checkbox"]').element.checked).toBe(true);
  });

  it('renomme en place au double-clic et valide avec Entrée', async () => {
    const wrapper = mount(TaskCard, { props: { task: aTask(), activeTag: null } });

    await wrapper.find('.task__text').trigger('dblclick');
    const input = wrapper.find('.task__edit');
    await input.setValue('TT filtre carburant');
    await input.trigger('keydown', { key: 'Enter' });

    expect(wrapper.emitted('rename')).toEqual([['TT filtre carburant']]);
    expect(wrapper.find('.task__edit').exists()).toBe(false);
  });

  it('annule le renommage avec Échap', async () => {
    const wrapper = mount(TaskCard, { props: { task: aTask(), activeTag: null } });

    await wrapper.find('.task__text').trigger('dblclick');
    await wrapper.find('.task__edit').trigger('keydown', { key: 'Escape' });

    expect(wrapper.emitted('rename')).toBeUndefined();
  });

  it('relaie les actions des boutons', async () => {
    const wrapper = mount(TaskCard, { props: { task: aTask(), activeTag: null } });

    await wrapper.find('input[type="checkbox"]').trigger('change');
    await wrapper.find('.task__priority').trigger('click');
    await wrapper.find('[aria-label="Modifier"]').trigger('click');
    await wrapper.find('[aria-label="Supprimer"]').trigger('click');

    expect(Object.keys(wrapper.emitted())).toEqual(
      expect.arrayContaining(['toggleDone', 'togglePriority', 'edit', 'remove']),
    );
  });
});
