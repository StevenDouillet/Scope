/** Colonne d'un {@link KanbanBoard}. */
export interface KanbanColumn<V extends string> {
  value: V;
  readonly label: string;
  /** Couleur de la pastille d'en-tête (variable CSS ou couleur). */
  color: string;
}
