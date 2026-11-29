import { ErreurApi, requete } from './client';

describe('requete', () => {
  afterEach(() => {
    vi.restoreAllMocks();
  });

  it('ajoute l’en-tête Bearer et lève le detail du ProblemDetail', async () => {
    const espion = vi.spyOn(globalThis, 'fetch').mockResolvedValue(
      new Response(JSON.stringify({ title: 'Conflit', status: 409, detail: 'Ce créneau est déjà pris.' }), {
        status: 409,
        headers: { 'Content-Type': 'application/problem+json' },
      }),
    );

    const promesse = requete('/api/rendez-vous', async () => 'jeton-test', { method: 'POST', corps: {} });
    await expect(promesse).rejects.toBeInstanceOf(ErreurApi);
    await expect(promesse).rejects.toThrow('Ce créneau est déjà pris.');

    const [, init] = espion.mock.calls[0]!;
    expect((init?.headers as Record<string, string>)['Authorization']).toBe('Bearer jeton-test');
  });
});
