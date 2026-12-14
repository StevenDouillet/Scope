import { createPinia, setActivePinia } from 'pinia';
import { beforeEach, describe, expect, it } from 'vitest';
import { SIDEBAR_STORAGE_KEY, useLayoutStore } from './layout';

describe('store de mise en page', () => {
  beforeEach(() => {
    localStorage.clear();
    setActivePinia(createPinia());
  });

  it('démarre déplié par défaut', () => {
    expect(useLayoutStore().sidebarCollapsed).toBe(false);
  });

  it("mémorise l'état replié sur l'appareil", () => {
    useLayoutStore().toggleSidebar();

    expect(localStorage.getItem(SIDEBAR_STORAGE_KEY)).toBe('1');
    setActivePinia(createPinia());
    expect(useLayoutStore().sidebarCollapsed).toBe(true);
  });
});
