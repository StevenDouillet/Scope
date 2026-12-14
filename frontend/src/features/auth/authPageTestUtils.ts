import { flushPromises, mount } from '@vue/test-utils';
import type { Component } from 'vue';
import { createMemoryHistory, createRouter } from 'vue-router';
import { createWebPlatform, setPlatformForTesting } from '@/platform/platformAdapter';
import { routes } from '@/router/routes';
import { ApiError } from '@/services/api/apiError';

/**
 * Monte une page de compte avec le vrai routeur, à l'adresse donnée (tests uniquement).
 *
 * @param component - Page à monter.
 * @param path - Adresse courante, paramètres compris (ex. `/reset-password?token=abc`).
 */
export async function mountAuthPage(component: Component, path: string) {
  setPlatformForTesting(createWebPlatform());
  const router = createRouter({ history: createMemoryHistory(), routes });
  await router.push(path);
  await router.isReady();
  const wrapper = mount(component, { global: { plugins: [router] } });
  await flushPromises();
  return { wrapper, router };
}

/** Erreur renvoyée par l'API des comptes, avec son type stable (tests uniquement). */
export function problem(status: number, code: string): ApiError {
  return new ApiError({ status, title: code, type: `urn:scope:problem:${code}` });
}
