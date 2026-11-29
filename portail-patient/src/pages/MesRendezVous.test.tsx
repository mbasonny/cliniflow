import { render, screen, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { AvecSession, json, simulerApi } from '../test/utilitaires';
import type { RendezVousResponse } from '../types';
import { MesRendezVous } from './MesRendezVous';

function rdv(id: number, debut: string, statut: RendezVousResponse['statut'], motif: string): RendezVousResponse {
  return {
    id,
    patientId: 1,
    patientNomComplet: 'Julie Tremblay',
    debut,
    fin: debut.replace(/T(\d{2}):00/, 'T$1:30'),
    motif,
    professionnel: 'Dre Martin',
    statut,
    niveauTriage: null,
  };
}

function rendre(onPrendreRendezVous = () => undefined) {
  return render(
    <AvecSession>
      <MesRendezVous onPrendreRendezVous={onPrendreRendezVous} />
    </AvecSession>,
  );
}

describe('MesRendezVous', () => {
  it('sépare les rendez-vous à venir (du plus proche au plus lointain) de l’historique', async () => {
    simulerApi({
      'GET /api/rendez-vous': () =>
        json([
          rdv(2, '2099-06-03T14:00:00', 'CONFIRME', 'Prise de sang'),
          rdv(1, '2099-06-01T09:00:00', 'PLANIFIE', 'Suivi annuel'),
          rdv(3, '2020-01-06T10:00:00', 'COMPLETE', 'Vaccin'),
          rdv(4, '2020-02-03T10:00:00', 'PLANIFIE', 'Rendez-vous passé'),
        ]),
    });
    rendre();

    const [aVenir, historique] = await screen.findAllByRole('list');
    const motifs = (liste: HTMLElement) =>
      within(liste)
        .getAllByRole('listitem')
        .map((li) => within(li).getByText(/Motif/).parentElement?.textContent);
    expect(motifs(aVenir!)).toEqual(['Motif : Suivi annuel', 'Motif : Prise de sang']);
    expect(motifs(historique!)).toEqual(['Motif : Rendez-vous passé', 'Motif : Vaccin']);
    expect(screen.getByRole('heading', { name: 'À venir' })).toBeInTheDocument();
    expect(screen.getByRole('heading', { name: 'Historique' })).toBeInTheDocument();
    expect(within(aVenir!).getAllByRole('button', { name: /Annuler/ })).toHaveLength(2);
    // Un rendez-vous passé ou complété ne peut plus être annulé.
    expect(within(historique!).queryByRole('button')).not.toBeInTheDocument();
    expect(within(historique!).getByText('Complété')).toBeInTheDocument();
  });

  it('invite à prendre un premier rendez-vous quand la liste est vide', async () => {
    simulerApi({ 'GET /api/rendez-vous': () => json([]) });
    const ouvrir = vi.fn();
    rendre(ouvrir);

    await userEvent.click(await screen.findByRole('button', { name: 'Prendre un premier rendez-vous' }));
    expect(screen.getByText('Vous n’avez aucun rendez-vous pour le moment.')).toBeInTheDocument();
    expect(ouvrir).toHaveBeenCalled();
  });

  it('affiche le detail du ProblemDetail renvoyé par l’API et permet de réessayer', async () => {
    let appels = 0;
    simulerApi({
      'GET /api/rendez-vous': () =>
        ++appels === 1
          ? json({ title: 'Accès refusé', status: 403, detail: 'Un patient ne peut consulter que son propre dossier.' }, 403)
          : json([rdv(1, '2099-06-01T09:00:00', 'PLANIFIE', 'Suivi annuel')]),
    });
    rendre();

    expect(await screen.findByText('Un patient ne peut consulter que son propre dossier.')).toBeInTheDocument();
    await userEvent.click(screen.getByRole('button', { name: 'Réessayer' }));
    expect(await screen.findByText(/Suivi annuel/)).toBeInTheDocument();
  });

  it('annule un rendez-vous après confirmation et l’annonce au patient', async () => {
    const api = simulerApi({
      'GET /api/rendez-vous': () => json([rdv(7, '2099-06-01T09:00:00', 'CONFIRME', 'Suivi annuel')]),
      'POST /api/rendez-vous/7/annulation': () => json(rdv(7, '2099-06-01T09:00:00', 'ANNULE', 'Suivi annuel')),
    });
    vi.spyOn(window, 'confirm').mockReturnValue(true);
    rendre();

    await userEvent.click(await screen.findByRole('button', { name: /Annuler/ }));

    expect(await screen.findByText('Le rendez-vous a été annulé.')).toBeInTheDocument();
    expect(screen.getByText('Annulé')).toBeInTheDocument();
    expect(api).toHaveBeenCalledWith('/api/rendez-vous/7/annulation', expect.objectContaining({ method: 'POST' }));
  });

  it('n’annule rien si le patient renonce', async () => {
    const api = simulerApi({
      'GET /api/rendez-vous': () => json([rdv(7, '2099-06-01T09:00:00', 'PLANIFIE', 'Suivi annuel')]),
    });
    vi.spyOn(window, 'confirm').mockReturnValue(false);
    rendre();

    await userEvent.click(await screen.findByRole('button', { name: /Annuler/ }));
    expect(api).toHaveBeenCalledTimes(1);
    expect(screen.getByText('Planifié')).toBeInTheDocument();
  });
});
