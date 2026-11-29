import { render, screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { App } from './App';
import { AuthProvider } from './auth/AuthProvider';
import { LangueProvider } from './LangueContext';
import { CLAIMS_PATIENT, jetonFactice, json, simulerApi } from './test/utilitaires';
import type { RendezVousResponse } from './types';

const RDV: RendezVousResponse = {
  id: 11,
  patientId: 1,
  patientNomComplet: 'Julie Tremblay',
  debut: '2099-06-01T09:30:00',
  fin: '2099-06-01T10:00:00',
  motif: 'Suivi de vaccination',
  professionnel: 'Dre Martin',
  statut: 'PLANIFIE',
  niveauTriage: null,
};

function rendrePortail() {
  // jsdom annonce un navigateur anglais : on fixe le français pour des libellés stables.
  window.localStorage.setItem('cliniflow.langue', 'fr');
  return render(
    <LangueProvider>
      <AuthProvider>
        <App />
      </AuthProvider>
    </LangueProvider>,
  );
}

describe('Portail patient : connexion (mode démo)', () => {
  it('connecte le patient de démonstration puis affiche ses rendez-vous lus dans l’API', async () => {
    const jeton = jetonFactice(CLAIMS_PATIENT);
    const api = simulerApi({
      'POST /api/auth/jeton': () => json({ accessToken: jeton, tokenType: 'Bearer', expiresIn: 28800 }),
      'GET /api/rendez-vous': () => json([RDV]),
    });
    const utilisateur = userEvent.setup();
    rendrePortail();

    await utilisateur.click(screen.getByRole('button', { name: 'Remplir avec le compte de démonstration' }));
    await utilisateur.click(screen.getByRole('button', { name: 'Se connecter' }));

    expect(await screen.findByText('Bonjour, Julie Tremblay')).toBeInTheDocument();
    expect(await screen.findByText(/Suivi de vaccination/)).toBeInTheDocument();

    const [urlConnexion, initConnexion] = api.mock.calls[0]!;
    expect(urlConnexion).toBe('/api/auth/jeton');
    expect(JSON.parse(String(initConnexion?.body))).toEqual({ nomUtilisateur: 'patient.demo', motDePasse: 'Demo123!' });

    const [urlListe, initListe] = api.mock.calls[1]!;
    expect(urlListe).toBe('/api/rendez-vous?patientId=1');
    expect((initListe?.headers as Record<string, string>)['Authorization']).toBe(`Bearer ${jeton}`);
    // Le jeton est conservé pour l'onglet seulement.
    expect(window.sessionStorage.getItem('cliniflow.portail.jeton')).toBe(jeton);
  });

  it('affiche un message clair si le mot de passe est invalide', async () => {
    simulerApi({
      'POST /api/auth/jeton': () =>
        json({ title: 'Authentification requise', status: 401, detail: 'Un jeton Bearer valide est requis.' }, 401),
    });
    const utilisateur = userEvent.setup();
    rendrePortail();

    await utilisateur.type(screen.getByLabelText('Nom d’utilisateur'), 'patient.demo');
    await utilisateur.type(screen.getByLabelText('Mot de passe'), 'mauvais');
    await utilisateur.click(screen.getByRole('button', { name: 'Se connecter' }));

    expect(await screen.findByRole('alert')).toHaveTextContent('Nom d’utilisateur ou mot de passe invalide.');
    expect(window.sessionStorage.getItem('cliniflow.portail.jeton')).toBeNull();
  });

  it('exige les deux champs avant d’appeler l’API', async () => {
    const api = simulerApi({});
    const utilisateur = userEvent.setup();
    rendrePortail();

    await utilisateur.click(screen.getByRole('button', { name: 'Se connecter' }));

    expect(screen.getByRole('alert')).toHaveTextContent('Veuillez saisir votre nom d’utilisateur et votre mot de passe.');
    expect(api).not.toHaveBeenCalled();
  });

  it('refuse un compte du personnel', async () => {
    const jetonMedecin = jetonFactice({
      preferred_username: 'medecin.demo',
      name: 'Claire Martin',
      realm_access: { roles: ['MEDECIN'] },
      exp: Math.floor(Date.now() / 1000) + 3600,
    });
    simulerApi({
      'POST /api/auth/jeton': () => json({ accessToken: jetonMedecin, tokenType: 'Bearer', expiresIn: 28800 }),
    });
    const utilisateur = userEvent.setup();
    rendrePortail();

    await utilisateur.type(screen.getByLabelText('Nom d’utilisateur'), 'medecin.demo');
    await utilisateur.type(screen.getByLabelText('Mot de passe'), 'Demo123!');
    await utilisateur.click(screen.getByRole('button', { name: 'Se connecter' }));

    expect(await screen.findByRole('alert')).toHaveTextContent('Ce portail est réservé aux patients.');
  });

  it('reprend la session de l’onglet, puis revient à la connexion quand l’API répond 401', async () => {
    const jeton = jetonFactice(CLAIMS_PATIENT);
    window.sessionStorage.setItem('cliniflow.portail.jeton', jeton);
    const api = simulerApi({
      'GET /api/rendez-vous': () =>
        json({ title: 'Authentification requise', status: 401, detail: 'Un jeton Bearer valide est requis.' }, 401),
    });
    rendrePortail();

    // Pas d'écran de connexion au départ : le jeton mémorisé est envoyé directement à l'API.
    await waitFor(() => expect(api).toHaveBeenCalled());
    expect((api.mock.calls[0]![1]?.headers as Record<string, string>)['Authorization']).toBe(`Bearer ${jeton}`);
    await waitFor(() => expect(screen.getByRole('alert')).toHaveTextContent('Votre session a expiré.'));
    expect(screen.getByRole('button', { name: 'Se connecter' })).toBeInTheDocument();
  });

  it('déconnecte le patient et oublie le jeton', async () => {
    window.sessionStorage.setItem('cliniflow.portail.jeton', jetonFactice(CLAIMS_PATIENT));
    simulerApi({ 'GET /api/rendez-vous': () => json([]) });
    const utilisateur = userEvent.setup();
    rendrePortail();

    const entete = await screen.findByRole('banner');
    await utilisateur.click(within(entete).getByRole('button', { name: 'Se déconnecter' }));

    expect(screen.getByRole('button', { name: 'Se connecter' })).toBeInTheDocument();
    expect(window.sessionStorage.getItem('cliniflow.portail.jeton')).toBeNull();
  });

  it('change de langue sans recharger les rendez-vous', async () => {
    window.sessionStorage.setItem('cliniflow.portail.jeton', jetonFactice(CLAIMS_PATIENT));
    const api = simulerApi({ 'GET /api/rendez-vous': () => json([RDV]) });
    const utilisateur = userEvent.setup();
    rendrePortail();

    await screen.findByText(/Suivi de vaccination/);
    await utilisateur.click(screen.getByRole('button', { name: 'Display the portal in English' }));

    expect(screen.getByRole('heading', { name: 'My appointments' })).toBeInTheDocument();
    expect(screen.getByText('Scheduled')).toBeInTheDocument();
    expect(api).toHaveBeenCalledTimes(1);
  });
});
