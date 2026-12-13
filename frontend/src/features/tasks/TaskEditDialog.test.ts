import { mount } from '@vue/test-utils';
import { afterEach, describe, expect, it } from 'vitest';
import TaskEditDialog from './TaskEditDialog.vue';
import { aTask } from './testing';

describe('fenêtre d’édition d’une tâche', () => {
  afterEach(() => {
    document.body.innerHTML = '';
  });

  it('enregistre le brouillon, deadline retirée comprise', async () => {
    const wrapper = mount(TaskEditDialog, {
      props: { task: aTask({ deadline: '2026-12-20' }) },
      attachTo: document.body,
    });
    const dialog = document.body.querySelector('[role="dialog"]');
    expect(dialog?.getAttribute('aria-label')).toBe('Modifier la tâche');

    const title = document.body.querySelector<HTMLInputElement>('input[required]');
    if (title) {
      title.value = '  TT frein  ';
      title.dispatchEvent(new Event('input'));
    }
    document.body.querySelector<HTMLButtonElement>('[title="Retirer la deadline"]')?.click();
    const priority = document.body.querySelector<HTMLInputElement>('.check-row input');
    priority?.click();
    await wrapper.vm.$nextTick();
    document.body.querySelector('form')?.dispatchEvent(new Event('submit'));

    expect(wrapper.emitted('save')).toEqual([
      [{ title: 'TT frein', status: 'TODO', priority: true, deadline: null }],
    ]);
    wrapper.unmount();
  });

  it('se ferme avec Échap', () => {
    const wrapper = mount(TaskEditDialog, { props: { task: aTask() }, attachTo: document.body });

    window.dispatchEvent(new KeyboardEvent('keydown', { key: 'Escape' }));

    expect(wrapper.emitted('close')).toHaveLength(1);
    wrapper.unmount();
  });
});
