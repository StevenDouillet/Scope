import { createRouter, createWebHashHistory } from 'vue-router';
import { installAuthGuard } from './guards';
import { routes } from './routes';

/**
 * Routeur de l'application.
 *
 * L'historique par hash (`#/tasks`) est obligatoire pour l'extension Chrome,
 * qui ne sert qu'un seul fichier `index.html` ; il est aussi utilisé pour le site
 * afin que les deux cibles se comportent à l'identique (ADR 0005).
 */
export const router = createRouter({
  history: createWebHashHistory(),
  routes,
});

installAuthGuard(router);

// Chaque changement de page repart en haut, comme dans l'application existante.
router.afterEach((to, from) => {
  if (to.path !== from.path) window.scrollTo(0, 0);
});
