/** Morceau de texte ; `link` vrai pour une adresse web à rendre cliquable. */
export interface TextPart {
  text: string;
  link: boolean;
}

/**
 * Sépare les adresses web du reste d'un texte (lien de visio dans les notes d'un événement).
 * Seuls `http` et `https` deviennent des liens ; la ponctuation finale n'en fait pas partie.
 */
export function splitLinks(text: string): TextPart[] {
  return text
    .split(/(https?:\/\/[^\s<>"]*[^\s<>".,;:!?)\]])/i)
    .map((part, index) => ({ text: part, link: index % 2 === 1 }))
    .filter((part) => part.text);
}
