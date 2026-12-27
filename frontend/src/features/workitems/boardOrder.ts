/** Carte rangée dans une colonne de kanban. */
interface BoardCard {
  id: string;
  status: string;
  /** Rang dans la colonne à partir de 1 ; 0 = pas placée, en tête. */
  position: number;
}

/**
 * Insère une carte dans la colonne de son statut et renumérote cette colonne à l'écran.
 *
 * @param items - Toutes les cartes de la page, dans l'ordre d'affichage. Les cartes masquées par
 *   un filtre comptent aussi, pour garder leur place.
 * @param card - Carte déplacée, déjà passée à son nouveau statut.
 * @param beforeId - Carte avant laquelle l'insérer, ou `null` pour la fin de la colonne.
 * @returns Les identifiants de la colonne de haut en bas, à envoyer à l'API.
 */
export function placeInColumn<T extends BoardCard>(
  items: readonly T[],
  card: T,
  beforeId: string | null,
): string[] {
  const column = items.filter((item) => item.status === card.status && item.id !== card.id);
  const index = column.findIndex((item) => item.id === beforeId);
  column.splice(index === -1 ? column.length : index, 0, card);
  column.forEach((item, rank) => {
    item.position = rank + 1;
  });
  return column.map((item) => item.id);
}
