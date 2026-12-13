import { mount } from '@vue/test-utils';
import { afterEach, describe, expect, it, vi } from 'vitest';
import { defineComponent, h } from 'vue';
import { useFreshData } from './useFreshData';

function setVisibility(state: DocumentVisibilityState): void {
  Object.defineProperty(document, 'visibilityState', { configurable: true, get: () => state });
  document.dispatchEvent(new Event('visibilitychange'));
}

describe('données fraîches', () => {
  afterEach(() => {
    setVisibility('visible');
  });

  it('charge à l’affichage puis à chaque retour sur l’onglet', () => {
    const load = vi.fn(() => Promise.resolve());
    const wrapper = mount(
      defineComponent({
        setup() {
          useFreshData(load);
          return () => h('div');
        },
      }),
    );
    expect(load).toHaveBeenCalledTimes(1);

    setVisibility('hidden');
    expect(load).toHaveBeenCalledTimes(1);
    setVisibility('visible');
    expect(load).toHaveBeenCalledTimes(2);

    wrapper.unmount();
    setVisibility('visible');
    expect(load).toHaveBeenCalledTimes(2);
  });
});
