import { mount } from '@vue/test-utils';
import { afterEach, beforeEach, describe, expect, it } from 'vitest';
import { createWebPlatform, setPlatformForTesting } from '@/platform/platformAdapter';
import ShortcutTile from './ShortcutTile.vue';

const shortcut = { id: 'a', name: 'Google Drive', url: 'https://drive.google.com/drive' };

describe('tuile de raccourci', () => {
  beforeEach(() => {
    setPlatformForTesting(createWebPlatform());
  });

  afterEach(() => {
    setPlatformForTesting(null);
  });

  it('affiche le numéro, l’hôte et l’icône du site', () => {
    const wrapper = mount(ShortcutTile, { props: { shortcut, index: 2, editing: false } });

    expect(wrapper.find('.tile__index').text()).toBe('03');
    expect(wrapper.find('small').text()).toBe('drive.google.com');
    expect(wrapper.find('img').attributes('src')).toBe('https://drive.google.com/favicon.ico');
  });

  it('affiche les initiales si l’icône ne charge pas', async () => {
    const wrapper = mount(ShortcutTile, { props: { shortcut, index: 0, editing: false } });

    await wrapper.find('img').trigger('error');

    expect(wrapper.find('.tile__avatar').text()).toBe('GD');
  });

  it('en mode Modifier, désactive le lien et propose la suppression', async () => {
    const wrapper = mount(ShortcutTile, { props: { shortcut, index: 0, editing: true } });

    expect(wrapper.attributes('draggable')).toBe('true');
    expect(wrapper.find('.tile__go').text()).toBe('Glisser pour déplacer');
    await wrapper.find('.tile__remove').trigger('click');
    expect(wrapper.emitted('remove')).toHaveLength(1);
  });
});
