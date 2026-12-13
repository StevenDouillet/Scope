import { parseGoogleSignInFragment } from './googleSignIn';

/**
 * Fragment de retour de Google capturé au chargement de la page (site web).
 *
 * Google renvoie l'ID token dans le fragment (`#id_token=…`), qui est aussi
 * utilisé par le routeur (`#/tasks`). Ce module doit donc être importé en
 * premier dans `main.ts` : il lit le fragment puis le remplace par `#/` avant
 * que le routeur ne l'interprète. Le jeton n'apparaît ainsi jamais dans
 * l'historique du navigateur.
 */
export const pendingRedirectFragment: string | null = (() => {
  const hash = window.location.hash;
  if (!parseGoogleSignInFragment(hash)) return null;
  window.history.replaceState(null, '', `${window.location.pathname}${window.location.search}#/`);
  return hash;
})();
