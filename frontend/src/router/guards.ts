import type { Router } from 'vue-router';
import { useSessionStore } from '@/stores/session';

/**
 * Protège les pages : sans session, redirection vers `/login` en mémorisant la
 * page demandée ; une fois connecté, `/login` renvoie vers la page demandée.
 *
 * Chaque navigation attend que la session initiale soit connue, pour ne pas
 * afficher la page de connexion pendant la restauration silencieuse.
 *
 * Ce garde n'est qu'un confort d'interface : l'autorisation réelle est faite
 * par le backend sur chaque requête.
 */
export function installAuthGuard(router: Router): void {
  router.beforeEach(async (to) => {
    const session = useSessionStore();
    await session.ready;
    const authenticated = session.status === 'authenticated';

    if (!authenticated && !to.meta.public) {
      return { name: 'login', query: to.fullPath === '/' ? {} : { redirect: to.fullPath } };
    }
    if (authenticated && to.name === 'login') {
      const redirect = typeof to.query.redirect === 'string' ? to.query.redirect : '/';
      return redirect.startsWith('/') ? redirect : '/';
    }
    return true;
  });
}
