const TEXT_ENTRY_TAGS = new Set(['INPUT', 'TEXTAREA', 'SELECT']);
const EDITABLE_SELECTOR = '[contenteditable]:not([contenteditable="false"])';

/**
 * Indique si l'élément reçoit actuellement une saisie de texte.
 *
 * Les raccourcis clavier à une touche (`B`, `/`, `T`) doivent être ignorés dans
 * ce cas pour ne pas intercepter ce que l'utilisateur tape. Un élément est
 * considéré éditable s'il est un champ de formulaire ou s'il se trouve dans une
 * zone `contenteditable` (le sélecteur fonctionne aussi sous jsdom, contrairement
 * à `isContentEditable`).
 *
 * @param element - Élément actif du document (`document.activeElement`).
 */
export function isTextEntry(element: Element | null): boolean {
  if (!(element instanceof HTMLElement)) return false;
  return TEXT_ENTRY_TAGS.has(element.tagName) || element.closest(EDITABLE_SELECTOR) !== null;
}
