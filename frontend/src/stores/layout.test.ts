import { createPinia, setActivePinia } from 'pinia';
import { beforeEach, describe, expect, it } from 'vitest';
import { LEGACY_SIDEBAR_STORAGE_KEY, SIDEBAR_STORAGE_KEY, useLayoutStore } from './layout';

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

  it("reprend la préférence de l'ancienne extension Homebase", () => {
    localStorage.setItem(LEGACY_SIDEBAR_STORAGE_KEY, '1');

    expect(useLayoutStore().sidebarCollapsed).toBe(true);
  });
});
