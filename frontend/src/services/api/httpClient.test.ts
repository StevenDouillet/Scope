import { afterEach, describe, expect, it, vi } from 'vitest';
import { ApiError } from './apiError';
import { http, setAccessTokenProvider, setUnauthorizedHandler } from './httpClient';

const jsonResponse = (body: unknown, init: ResponseInit = {}) =>
  new Response(JSON.stringify(body), {
    status: 200,
    headers: { 'Content-Type': 'application/json' },
    ...init,
  });

describe('client HTTP', () => {
  afterEach(() => {
    setAccessTokenProvider(() => null);
  });

  it('préfixe /api/v1, ajoute les paramètres et décode le JSON', async () => {
    const fetchMock = vi.spyOn(globalThis, 'fetch').mockResolvedValue(jsonResponse({ ok: true }));

    const result = await http.get<{ ok: boolean }>('/tasks', {
      query: { status: 'TODO', page: 2, skipped: undefined },
    });

    expect(result).toEqual({ ok: true });
    expect(fetchMock).toHaveBeenCalledWith('/api/v1/tasks?status=TODO&page=2', expect.anything());
  });

  it('sérialise le corps et envoie le jeton quand il existe', async () => {
    const fetchMock = vi.spyOn(globalThis, 'fetch').mockResolvedValue(jsonResponse({}));
    setAccessTokenProvider(() => 'jeton');

    await http.post('/tasks', { title: 'Prendre un VPS' });

    const init = fetchMock.mock.calls[0]?.[1];
    const headers = new Headers(init?.headers);
    expect(init?.body).toBe('{"title":"Prendre un VPS"}');
    expect(headers.get('Authorization')).toBe('Bearer jeton');
    expect(headers.get('Content-Type')).toBe('application/json');
  });

  it("n'envoie pas le jeton d'accès aux routes d'authentification", async () => {
    const fetchMock = vi.spyOn(globalThis, 'fetch').mockResolvedValue(jsonResponse({}));
    setAccessTokenProvider(() => 'jeton-expire');

    await http.post('/auth/refresh', { refreshToken: 'r' });

    expect(new Headers(fetchMock.mock.calls[0]?.[1]?.headers).has('Authorization')).toBe(false);
  });

  it('renvoie undefined pour une réponse 204', async () => {
    vi.spyOn(globalThis, 'fetch').mockResolvedValue(new Response(null, { status: 204 }));

    await expect(http.delete('/tasks/1')).resolves.toBeUndefined();
  });

  it('convertit un ProblemDetail en ApiError avec les erreurs de champ', async () => {
    vi.spyOn(globalThis, 'fetch').mockResolvedValue(
      jsonResponse(
        {
          title: 'Données invalides',
          status: 400,
          detail: 'La requête contient des données invalides.',
          errors: [{ field: 'title', message: 'Le titre est obligatoire' }],
        },
        { status: 400 },
      ),
    );

    const error = await http.post('/tasks', {}).catch((e: unknown) => e);

    expect(error).toBeInstanceOf(ApiError);
    expect(error).toMatchObject({
      status: 400,
      message: 'La requête contient des données invalides.',
      fieldErrors: [{ field: 'title', message: 'Le titre est obligatoire' }],
    });
  });

  it("construit une erreur générique quand le corps n'est pas un ProblemDetail", async () => {
    vi.spyOn(globalThis, 'fetch').mockResolvedValue(
      new Response('<html>', { status: 502, statusText: 'Bad Gateway' }),
    );

    const error = await http.get('/tasks').catch((e: unknown) => e);

    expect(error).toMatchObject({ status: 502, title: 'Bad Gateway' });
  });

  it('signale un serveur injoignable avec le statut 0', async () => {
    vi.spyOn(globalThis, 'fetch').mockRejectedValue(new TypeError('Failed to fetch'));

    const error = await http.get('/tasks').catch((e: unknown) => e);

    expect(error).toBeInstanceOf(ApiError);
    expect((error as ApiError).isNetworkError).toBe(true);
  });

  it("propage l'annulation sans la transformer en erreur réseau", async () => {
    vi.spyOn(globalThis, 'fetch').mockRejectedValue(new DOMException('Annulé', 'AbortError'));

    await expect(http.get('/tasks')).rejects.toHaveProperty('name', 'AbortError');
  });
});

describe('renouvellement sur 401', () => {
  afterEach(() => {
    setUnauthorizedHandler(null);
  });

  it('renouvelle le jeton puis rejoue la requête une seule fois', async () => {
    let token = 'expire';
    setAccessTokenProvider(() => token);
    setUnauthorizedHandler(() => {
      token = 'neuf';
      return Promise.resolve(true);
    });
    const fetchMock = vi
      .spyOn(globalThis, 'fetch')
      .mockResolvedValueOnce(new Response(null, { status: 401 }))
      .mockResolvedValueOnce(jsonResponse({ ok: true }));

    await expect(http.get('/tasks')).resolves.toEqual({ ok: true });
    expect(fetchMock).toHaveBeenCalledTimes(2);
    expect(new Headers(fetchMock.mock.calls[1]?.[1]?.headers).get('Authorization')).toBe(
      'Bearer neuf',
    );
  });

  it("ne rejoue pas les routes d'authentification", async () => {
    const handler = vi.fn(() => Promise.resolve(true));
    setUnauthorizedHandler(handler);
    vi.spyOn(globalThis, 'fetch').mockResolvedValue(
      jsonResponse({ title: 'Session expirée', status: 401 }, { status: 401 }),
    );

    await expect(http.post('/auth/refresh', {})).rejects.toMatchObject({ status: 401 });
    expect(handler).not.toHaveBeenCalled();
  });

  it('renvoie le 401 si le renouvellement échoue', async () => {
    setUnauthorizedHandler(() => Promise.resolve(false));
    vi.spyOn(globalThis, 'fetch').mockResolvedValue(
      jsonResponse({ title: 'Authentification requise', status: 401 }, { status: 401 }),
    );

    await expect(http.get('/tasks')).rejects.toMatchObject({ status: 401 });
  });
});
