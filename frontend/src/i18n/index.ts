import { ref, watchEffect } from 'vue';
import { en } from './messages/en';
import { fr, type Messages } from './messages/fr';

/** Langues de l'interface, enregistrées sur l'utilisateur (`PUT /me/settings`). */
export type Locale = 'fr' | 'en';

export const LOCALES: readonly Locale[] = ['fr', 'en'];

type Leaves<T, P extends string = ''> = {
  [K in keyof T & string]: T[K] extends string ? `${P}${K}` : Leaves<T[K], `${P}${K}.`>;
}[keyof T & string];

/** Clé d'un message, vérifiée à la compilation (`'nav.tasks'`, `'common.save'`…). */
export type MessageKey = Leaves<Messages>;

/** Clés ayant une forme au singulier (`.one`) et au pluriel (`.other`). */
type PluralKey<K extends string = MessageKey> = K extends `${infer Base}.one` ? Base : never;

/** Valeurs insérées dans un message à la place de `{nom}`. */
export type MessageParams = Record<string, string | number>;

const catalogs: Record<Locale, Messages> = { fr, en };

/** Code BCP 47 utilisé pour formater dates et nombres. */
const INTL_LOCALES: Record<Locale, string> = { fr: 'fr-FR', en: 'en-US' };

/** Langue du navigateur, utilisée tant que l'utilisateur n'est pas connecté. */
function browserLocale(): Locale {
  return typeof navigator !== 'undefined' && navigator.language.toLowerCase().startsWith('en')
    ? 'en'
    : 'fr';
}

/**
 * Langue courante. État global volontairement hors de Pinia : il est lu partout,
 * y compris par des fonctions utilitaires appelées hors composant. La lecture
 * dans un rendu suffit à le rendre réactif.
 */
export const locale = ref<Locale>(browserLocale());

if (typeof document !== 'undefined') {
  watchEffect(() => {
    document.documentElement.lang = locale.value;
  });
}

/** Change la langue de l'interface (sans l'enregistrer côté serveur). */
export function setLocale(next: string | null | undefined): void {
  if (next === 'fr' || next === 'en') locale.value = next;
}

/** Code `Intl` de la langue courante (`fr-FR`, `en-US`). */
export const intlLocale = (): string => INTL_LOCALES[locale.value];

function lookup(catalog: Messages, key: string): string | undefined {
  let node: unknown = catalog;
  for (const part of key.split('.')) {
    if (typeof node !== 'object' || node === null) return undefined;
    node = (node as Record<string, unknown>)[part];
  }
  return typeof node === 'string' ? node : undefined;
}

/**
 * Message traduit dans la langue courante ; repli sur le français, puis sur la clé.
 *
 * @param key - Clé du message.
 * @param params - Valeurs remplaçant les `{nom}` du message.
 */
export function t(key: MessageKey, params?: MessageParams): string {
  const message = lookup(catalogs[locale.value], key) ?? lookup(fr, key) ?? key;
  if (!params) return message;
  return message.replace(/\{(\w+)\}/g, (match, name: string) =>
    name in params ? String(params[name]) : match,
  );
}

/**
 * Valeur accompagnée d'un libellé traduit, relu à chaque accès : les listes
 * statiques (statuts, colonnes, menu) suivent ainsi le changement de langue.
 */
export function labelled<V extends string>(
  value: V,
  key: MessageKey,
): { value: V; readonly label: string } {
  return {
    value,
    get label() {
      return t(key);
    },
  };
}

/**
 * Message accordé au nombre : `<clé>.one` ou `<clé>.other`, avec `{count}` remplacé.
 * En français, 0 et 1 prennent le singulier ; en anglais, seul 1.
 */
export function tn(key: PluralKey, count: number, params?: MessageParams): string {
  const singular = locale.value === 'fr' ? Math.abs(count) < 2 : Math.abs(count) === 1;
  return t(`${key}.${singular ? 'one' : 'other'}` as MessageKey, { count, ...params });
}
