import { useCallback, useEffect, useState } from 'react';
import { apiRendezVous } from '../api/client';
import { useAuth } from '../auth/AuthProvider';
import { BadgeStatut } from '../components/BadgeStatut';
import { Message } from '../components/Message';
import { useLangue } from '../LangueContext';
import type { RendezVousResponse } from '../types';

type Etat =
  | { phase: 'chargement' }
  | { phase: 'erreur'; message?: string }
  | { phase: 'pret'; rendezVous: RendezVousResponse[] };

const ANNULABLES = new Set(['PLANIFIE', 'CONFIRME']);

export function MesRendezVous({ onPrendreRendezVous }: { onPrendreRendezVous: () => void }) {
  const { obtenirJeton, patientId } = useAuth();
  const { t, locale } = useLangue();
  const [etat, setEtat] = useState<Etat>({ phase: 'chargement' });
  const [enAnnulation, setEnAnnulation] = useState<number | null>(null);
  const [succes, setSucces] = useState<string>();
  const [erreurAction, setErreurAction] = useState<string>();

  const charger = useCallback(async () => {
    setEtat({ phase: 'chargement' });
    try {
      const liste = await apiRendezVous.listerParPatient(patientId, obtenirJeton);
      // Les rendez-vous les plus proches apparaissent en premier.
      liste.sort((a, b) => a.debut.localeCompare(b.debut));
      setEtat({ phase: 'pret', rendezVous: liste });
    } catch (e) {
      // Sans message exploitable, le texte générique est traduit au moment du rendu.
      // Ainsi, changer de langue ne relance pas le chargement.
      setEtat({ phase: 'erreur', message: e instanceof Error ? e.message : undefined });
    }
  }, [patientId, obtenirJeton]);

  useEffect(() => {
    void charger();
  }, [charger]);

  async function annuler(rdv: RendezVousResponse) {
    if (!window.confirm(t('confirmerAnnulation'))) {
      return;
    }
    setEnAnnulation(rdv.id);
    setSucces(undefined);
    setErreurAction(undefined);
    try {
      const misAJour = await apiRendezVous.annuler(rdv.id, obtenirJeton);
      setEtat((courant) =>
        courant.phase === 'pret'
          ? { ...courant, rendezVous: courant.rendezVous.map((r) => (r.id === rdv.id ? { ...r, ...misAJour } : r)) }
          : courant,
      );
      setSucces(t('rendezVousAnnule'));
    } catch (e) {
      setErreurAction(e instanceof Error ? e.message : t('erreurInconnue'));
    } finally {
      setEnAnnulation(null);
    }
  }

  const formatDate = new Intl.DateTimeFormat(locale, { dateStyle: 'full' });
  const formatHeure = new Intl.DateTimeFormat(locale, { timeStyle: 'short' });

  // À venir : planifiés ou confirmés et pas encore terminés, du plus proche au plus lointain.
  // Historique : tout le reste (passés, annulés, complétés), du plus récent au plus ancien.
  const maintenant = Date.now();
  const tous = etat.phase === 'pret' ? etat.rendezVous : [];
  const estAVenir = (rdv: RendezVousResponse) => ANNULABLES.has(rdv.statut) && new Date(rdv.fin).getTime() > maintenant;
  const aVenir = tous.filter(estAVenir);
  const historique = tous.filter((rdv) => !estAVenir(rdv)).reverse();

  function carte(rdv: RendezVousResponse, annulable: boolean) {
    const debut = new Date(rdv.debut);
    const fin = new Date(rdv.fin);
    return (
      <li
        key={rdv.id}
        className="flex flex-col gap-3 rounded-xl bg-white p-4 shadow-sm ring-1 ring-slate-200 sm:flex-row sm:items-center sm:justify-between"
      >
        <div className="space-y-1">
          <p className="font-semibold first-letter:uppercase">{formatDate.format(debut)}</p>
          <p className="text-sm text-slate-700">
            <time dateTime={rdv.debut}>{formatHeure.format(debut)}</time>
            {' – '}
            <time dateTime={rdv.fin}>{formatHeure.format(fin)}</time> {t('avec')} {rdv.professionnel}
          </p>
          <p className="text-sm text-slate-600">
            <span className="font-medium">{t('motif')} :</span> {rdv.motif}
          </p>
        </div>
        <div className="flex items-center gap-3">
          <BadgeStatut statut={rdv.statut} />
          {annulable && (
            <button
              type="button"
              onClick={() => void annuler(rdv)}
              disabled={enAnnulation === rdv.id}
              aria-label={`${t('annuler')} : ${formatDate.format(debut)} ${formatHeure.format(debut)}`}
              className="rounded-lg border border-rose-300 px-3 py-1.5 text-sm font-medium text-rose-700 hover:bg-rose-50 disabled:cursor-wait disabled:opacity-60"
            >
              {enAnnulation === rdv.id ? t('annulationEnCours') : t('annuler')}
            </button>
          )}
        </div>
      </li>
    );
  }

  return (
    <section aria-labelledby="titre-mes-rdv" className="space-y-4">
      <h2 id="titre-mes-rdv" className="text-xl font-semibold">
        {t('ongletMesRendezVous')}
      </h2>

      <Message type="succes">{succes}</Message>
      <Message type="erreur">{erreurAction}</Message>

      {etat.phase === 'chargement' && (
        <div role="status" aria-live="polite" className="space-y-3">
          <span className="sr-only">{t('chargement')}</span>
          {[0, 1, 2].map((i) => (
            <div key={i} aria-hidden="true" className="h-24 animate-pulse rounded-xl bg-slate-200" />
          ))}
        </div>
      )}

      {etat.phase === 'erreur' && (
        <div role="alert" className="rounded-xl border border-rose-300 bg-rose-50 p-4 text-rose-900">
          <p className="mb-3">{etat.message ?? t('erreurInconnue')}</p>
          <button
            type="button"
            onClick={() => void charger()}
            className="rounded-lg bg-rose-700 px-3 py-1.5 text-sm font-medium text-white hover:bg-rose-800"
          >
            {t('reessayer')}
          </button>
        </div>
      )}

      {etat.phase === 'pret' && etat.rendezVous.length === 0 && (
        <div className="rounded-xl border border-dashed border-slate-300 bg-white p-8 text-center">
          <p className="mb-4 text-slate-600">{t('listeVide')}</p>
          <button
            type="button"
            onClick={onPrendreRendezVous}
            className="rounded-lg bg-sky-700 px-4 py-2 font-medium text-white hover:bg-sky-800"
          >
            {t('listeVideAction')}
          </button>
        </div>
      )}

      {etat.phase === 'pret' && aVenir.length > 0 && (
        <>
          <h3 className="text-sm font-semibold tracking-wide text-slate-600 uppercase">{t('aVenir')}</h3>
          <ul className="space-y-3">{aVenir.map((rdv) => carte(rdv, true))}</ul>
        </>
      )}

      {etat.phase === 'pret' && historique.length > 0 && (
        <>
          <h3 className="text-sm font-semibold tracking-wide text-slate-600 uppercase">{t('historique')}</h3>
          <ul className="space-y-3">{historique.map((rdv) => carte(rdv, false))}</ul>
        </>
      )}
    </section>
  );
}
