import { mount } from '@vue/test-utils';
import { createPinia, setActivePinia } from 'pinia';
import { beforeEach, describe, expect, it } from 'vitest';
import { nextTick } from 'vue';
import { useLayoutStore } from '@/stores/layout';
import TaskForm from './TaskForm.vue';

describe('formulaire de tâche', () => {
  beforeEach(() => {
    setActivePinia(createPinia());
  });

  it('ajoute une tâche prioritaire puis vide le champ', async () => {
    const wrapper = mount(TaskForm);

    await wrapper.find('input').setValue('Planches cuisine');
    await wrapper.find('[title="Prioritaire"]').trigger('click');
    await wrapper.find('form').trigger('submit');

    expect(wrapper.emitted('add')).toEqual([['Planches cuisine', true]]);
    expect(wrapper.find<HTMLInputElement>('input').element.value).toBe('');
    expect(wrapper.find('[title="Prioritaire"]').attributes('aria-pressed')).toBe('false');
  });

  it('ignore un titre vide', async () => {
    const wrapper = mount(TaskForm);

    await wrapper.find('input').setValue('   ');
    await wrapper.find('form').trigger('submit');

    expect(wrapper.emitted('add')).toBeUndefined();
  });

  it('prend le focus demandé par le raccourci T', async () => {
    const layout = useLayoutStore();
    layout.requestTaskInputFocus();
    const wrapper = mount(TaskForm, { attachTo: document.body });
    await nextTick();
    await nextTick();

    expect(document.activeElement).toBe(wrapper.find('input').element);
    expect(layout.taskInputFocusPending).toBe(false);
    wrapper.unmount();
  });
});
