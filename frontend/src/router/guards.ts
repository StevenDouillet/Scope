import type { LocationQueryValue, Router } from 'vue-router';
import { passwordAccountsEnabled } from '@/features/auth/passwordAccounts';
import { useModulesStore } from '@/stores/modules';
import { useSessionStore } from '@/stores/session';

/**
 * Page où revenir après la connexion : le paramètre `redirect` s'il désigne une
 * page de l'application, la vue d'ensemble sinon (jamais un autre site).
 *
 * @param redirect - Valeur de `route.query.redirect`.
 */
export function redirectTarget(
  redirect: LocationQueryValue | LocationQueryValue[] | undefined,
): string {
  return typeof redirect === 'string' && redirect.startsWith('/') && !redirect.startsWith('//')
    ? redirect
    : '/';
}

/**
 * Protège les pages : sans session, redirection vers `/login` en mémorisant la
 * page demandée ; une fois connecté, les pages réservées aux visiteurs (connexion,
 * inscription, mot de passe oublié) renvoient vers la page demandée. Les pages des
 * comptes par e-mail renvoient vers la connexion quand ils sont fermés (réglage en base).
 * Les pages d'un module désactivé dans les réglages renvoient vers la vue d'ensemble.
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
    if (authenticated && to.meta.guestOnly) {
      return redirectTarget(to.query.redirect);
    }
    if (to.meta.passwordAccounts && !(await passwordAccountsEnabled())) {
      return { name: 'login' };
    }
    if (authenticated && !to.meta.public) {
      const modules = useModulesStore();
      await modules.ensureLoaded();
      if (to.meta.module && !modules.isEnabled(to.meta.module)) return { name: 'overview' };
    }
    return true;
  });
}
