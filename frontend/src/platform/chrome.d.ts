/**
 * Sous-ensemble des API Chrome utilisées par l'extension (évite une dépendance
 * à `@types/chrome` pour quelques fonctions).
 */
declare namespace chrome {
  namespace identity {
    function getRedirectURL(path?: string): string;
    function launchWebAuthFlow(details: {
      url: string;
      interactive: boolean;
    }): Promise<string | undefined>;
  }
  namespace runtime {
    const id: string;
  }
  namespace storage {
    interface StorageArea {
      get(key: string): Promise<Record<string, unknown>>;
      set(items: Record<string, unknown>): Promise<void>;
      remove(key: string): Promise<void>;
    }
    const local: StorageArea;
  }
}
