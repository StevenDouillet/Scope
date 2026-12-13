import { mount } from '@vue/test-utils';
import { describe, expect, it } from 'vitest';
import TagBar from './TagBar.vue';

const tags = [
  { key: 'tt', label: 'TT', count: 4 },
  { key: 'kdo', label: 'Kdo', count: 2 },
];

describe('barre d’étiquettes', () => {
  it('n’affiche rien sans étiquette', () => {
    const wrapper = mount(TagBar, { props: { tags: [], modelValue: null } });

    expect(wrapper.html()).toBe('<!--v-if-->');
  });

  it('active puis retire le filtre', async () => {
    const wrapper = mount(TagBar, { props: { tags, modelValue: null } });

    await wrapper.findAll('.chip')[0]?.trigger('click');
    expect(wrapper.emitted('update:modelValue')).toEqual([['tt']]);

    await wrapper.setProps({ modelValue: 'tt' });
    expect(wrapper.find('.chip--active').text()).toContain('TT');
    await wrapper.find('.tag-bar__clear').trigger('click');
    expect(wrapper.emitted('update:modelValue')?.at(-1)).toEqual([null]);
  });
});
