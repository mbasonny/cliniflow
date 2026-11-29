import { fireEvent, render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { AvecSession, json, simulerApi } from '../test/utilitaires';
import { PrendreRendezVous } from './PrendreRendezVous';

const CLINIQUE = {
  nom: 'Clinique de démonstration CliniFlow',
  heureOuverture: '08:00:00',
  heureFermeture: '17:00:00',
  professionnels: ['Dre Martin', 'Dr Ngono'],
};

// Un lundi lointain : la validation côté client compare avec l'heure réelle.
const LUNDI = '2099-06-01';

function rendre() {
  return render(
    <AvecSession>
      <PrendreRendezVous />
    </AvecSession>,
  );
}

describe('PrendreRendezVous', () => {
  it('propose les professionnels de la clinique et les plages libres, puis envoie la demande', async () => {
    const api = simulerApi({
      'GET /api/clinique': () => json(CLINIQUE),
      'GET /api/rendez-vous/disponibilites': () =>
        json([
          { professionnel: 'Dr Ngono', debut: `${LUNDI}T09:00:00`, fin: `${LUNDI}T09:30:00` },
          { professionnel: 'Dr Ngono', debut: `${LUNDI}T10:30:00`, fin: `${LUNDI}T11:00:00` },
        ]),
      'POST /api/rendez-vous': (init) => json({ id: 99, ...JSON.parse(String(init?.body)), statut: 'PLANIFIE' }, 201),
    });
    const utilisateur = userEvent.setup();
    rendre();

    await screen.findByRole('option', { name: 'Dr Ngono' });
    fireEvent.change(screen.getByLabelText('Date'), { target: { value: LUNDI } });
    await utilisateur.selectOptions(screen.getByLabelText('Professionnel de la santé'), 'Dr Ngono');
    await utilisateur.click(await screen.findByRole('button', { name: '10:30' }));
    expect(screen.getByLabelText('Heure')).toHaveValue('10:30');
    await utilisateur.type(screen.getByLabelText('Motif de la consultation'), '  Douleur au genou ');
    await utilisateur.click(screen.getByRole('button', { name: 'Demander le rendez-vous' }));

    expect(await screen.findByText('Votre demande de rendez-vous a été enregistrée.')).toBeInTheDocument();
    const appelDisponibilites = api.mock.calls.find(([url]) => String(url).includes('disponibilites'));
    expect(appelDisponibilites?.[0]).toBe(`/api/rendez-vous/disponibilites?date=${LUNDI}&professionnel=Dr%20Ngono`);
    const envoi = api.mock.calls.find(([, init]) => init?.method === 'POST');
    expect(JSON.parse(String(envoi?.[1]?.body))).toEqual({
      patientId: 1,
      debut: `${LUNDI}T10:30:00`,
      dureeMinutes: 30,
      motif: 'Douleur au genou',
      professionnel: 'Dr Ngono',
    });
    // Le formulaire est vidé pour une prochaine demande.
    expect(screen.getByLabelText('Motif de la consultation')).toHaveValue('');
  });

  it('signale les champs manquants sans appeler l’API de création', async () => {
    const api = simulerApi({ 'GET /api/clinique': () => json(CLINIQUE) });
    rendre();

    await userEvent.click(screen.getByRole('button', { name: 'Demander le rendez-vous' }));

    expect(screen.getByRole('alert')).toHaveTextContent('Le formulaire contient des erreurs.');
    expect(screen.getByText('Veuillez indiquer une date.')).toBeInTheDocument();
    expect(screen.getByText('Veuillez choisir un professionnel.')).toBeInTheDocument();
    expect(screen.getByText('Veuillez décrire le motif de la consultation.')).toBeInTheDocument();
    expect(screen.getByLabelText('Date')).toHaveFocus();
    expect(api.mock.calls.some(([, init]) => init?.method === 'POST')).toBe(false);
  });

  it('refuse un samedi, comme l’API', async () => {
    simulerApi({ 'GET /api/clinique': () => json(CLINIQUE), 'GET /api/rendez-vous/disponibilites': () => json([]) });
    rendre();

    fireEvent.change(screen.getByLabelText('Date'), { target: { value: '2099-06-06' } });
    fireEvent.change(screen.getByLabelText('Heure'), { target: { value: '09:00' } });
    await userEvent.click(screen.getByRole('button', { name: 'Demander le rendez-vous' }));

    expect(screen.getByText('La clinique est fermée la fin de semaine.')).toBeInTheDocument();
  });

  it('affiche le refus métier de l’API (422) au patient', async () => {
    simulerApi({
      'GET /api/clinique': () => json(CLINIQUE),
      'GET /api/rendez-vous/disponibilites': () => json([]),
      'POST /api/rendez-vous': () =>
        json({ title: 'Règle métier', status: 422, detail: 'Ce créneau chevauche un autre rendez-vous.' }, 422),
    });
    const utilisateur = userEvent.setup();
    rendre();

    await screen.findByRole('option', { name: 'Dre Martin' });
    fireEvent.change(screen.getByLabelText('Date'), { target: { value: LUNDI } });
    fireEvent.change(screen.getByLabelText('Heure'), { target: { value: '09:00' } });
    await utilisateur.selectOptions(screen.getByLabelText('Professionnel de la santé'), 'Dre Martin');
    expect(await screen.findByText('Aucune plage libre ce jour-là pour ce professionnel.')).toBeInTheDocument();
    await utilisateur.type(screen.getByLabelText('Motif de la consultation'), 'Renouvellement');
    await utilisateur.click(screen.getByRole('button', { name: 'Demander le rendez-vous' }));

    await waitFor(() =>
      expect(screen.getByRole('alert')).toHaveTextContent('Ce créneau chevauche un autre rendez-vous.'),
    );
    // Les valeurs saisies sont conservées pour que le patient corrige sa demande.
    expect(screen.getByLabelText('Motif de la consultation')).toHaveValue('Renouvellement');
  });
});
