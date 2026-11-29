import { useState, type FormEvent } from 'react';
import { apiRendezVous } from '../api/client';
import { useAuth } from '../auth/AuthProvider';
import { Message } from '../components/Message';
import { useLangue } from '../LangueContext';
import type { CleTraduction } from '../i18n';
import { DUREE_RENDEZ_VOUS_MINUTES, validerCreneau, versDateHeureLocale } from '../validation';

// Liste fixe pour la démonstration. Une vraie application interrogerait l'API.
const PROFESSIONNELS = ['Dre Martin', 'Dr Gagnon', 'Dre Nguyen', 'Dr Roy'];

interface Formulaire {
  date: string;
  heure: string;
  motif: string;
  professionnel: string;
}

type Erreurs = Partial<Record<keyof Formulaire, CleTraduction>>;

const VIDE: Formulaire = { date: '', heure: '', motif: '', professionnel: '' };

function aujourdhuiLocal(): string {
  const d = new Date();
  const pad = (n: number) => String(n).padStart(2, '0');
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`;
}

export function PrendreRendezVous() {
  const { obtenirJeton, patientId } = useAuth();
  const { t } = useLangue();
  const [valeurs, setValeurs] = useState<Formulaire>(VIDE);
  const [erreurs, setErreurs] = useState<Erreurs>({});
  const [envoi, setEnvoi] = useState(false);
  const [erreurServeur, setErreurServeur] = useState<string>();
  const [succes, setSucces] = useState<string>();

  function modifier(champ: keyof Formulaire, valeur: string) {
    setValeurs((v) => ({ ...v, [champ]: valeur }));
    // L'erreur d'un champ disparaît dès que le patient le corrige.
    setErreurs((e) => ({ ...e, [champ]: undefined }));
  }

  async function soumettre(evenement: FormEvent<HTMLFormElement>) {
    evenement.preventDefault();
    setErreurServeur(undefined);
    setSucces(undefined);

    const nouvellesErreurs: Erreurs = { ...validerCreneau({ date: valeurs.date, heure: valeurs.heure }) };
    if (!valeurs.motif.trim()) nouvellesErreurs.motif = 'erreurMotifRequis';
    if (!valeurs.professionnel) nouvellesErreurs.professionnel = 'erreurProfessionnelRequis';
    setErreurs(nouvellesErreurs);

    const premierChampInvalide = (Object.keys(nouvellesErreurs) as (keyof Formulaire)[]).find(
      (cle) => nouvellesErreurs[cle],
    );
    if (premierChampInvalide) {
      // Le focus est déplacé sur le premier champ en erreur pour guider le patient.
      document.getElementById(`champ-${premierChampInvalide}`)?.focus();
      return;
    }

    setEnvoi(true);
    try {
      await apiRendezVous.creer(
        {
          patientId,
          debut: versDateHeureLocale(valeurs),
          dureeMinutes: DUREE_RENDEZ_VOUS_MINUTES,
          motif: valeurs.motif.trim(),
          professionnel: valeurs.professionnel,
        },
        obtenirJeton,
      );
      setValeurs(VIDE);
      setSucces(t('rendezVousCree'));
    } catch (e) {
      setErreurServeur(e instanceof Error ? e.message : t('erreurInconnue'));
    } finally {
      setEnvoi(false);
    }
  }

  const aDesErreurs = Object.values(erreurs).some(Boolean);
  const classeChamp = (champ: keyof Formulaire) =>
    `mt-1 block w-full rounded-lg border bg-white px-3 py-2 shadow-sm ${
      erreurs[champ] ? 'border-rose-500' : 'border-slate-300'
    }`;

  function erreurDe(champ: keyof Formulaire) {
    const cle = erreurs[champ];
    return cle ? (
      <p id={`erreur-${champ}`} className="mt-1 text-sm text-rose-700">
        {t(cle)}
      </p>
    ) : null;
  }

  const descripteur = (champ: keyof Formulaire, aide?: string) =>
    [aide, erreurs[champ] ? `erreur-${champ}` : undefined].filter(Boolean).join(' ') || undefined;

  return (
    <section aria-labelledby="titre-prendre-rdv" className="space-y-4">
      <h2 id="titre-prendre-rdv" className="text-xl font-semibold">
        {t('ongletPrendreRendezVous')}
      </h2>

      <Message type="succes">{succes}</Message>
      <Message type="erreur">{erreurServeur ?? (aDesErreurs ? t('erreursFormulaire') : undefined)}</Message>

      <form
        noValidate
        onSubmit={(e) => void soumettre(e)}
        className="space-y-4 rounded-xl bg-white p-6 shadow-sm ring-1 ring-slate-200"
      >
        <div className="grid gap-4 sm:grid-cols-2">
          <div>
            <label htmlFor="champ-date" className="block text-sm font-medium">
              {t('champDate')}
            </label>
            <input
              id="champ-date"
              type="date"
              required
              min={aujourdhuiLocal()}
              value={valeurs.date}
              onChange={(e) => modifier('date', e.target.value)}
              aria-invalid={Boolean(erreurs.date)}
              aria-describedby={descripteur('date')}
              className={classeChamp('date')}
            />
            {erreurDe('date')}
          </div>
          <div>
            <label htmlFor="champ-heure" className="block text-sm font-medium">
              {t('champHeure')}
            </label>
            <input
              id="champ-heure"
              type="time"
              required
              min="08:00"
              max="16:30"
              step={900}
              value={valeurs.heure}
              onChange={(e) => modifier('heure', e.target.value)}
              aria-invalid={Boolean(erreurs.heure)}
              aria-describedby={descripteur('heure', 'aide-heure')}
              className={classeChamp('heure')}
            />
            <p id="aide-heure" className="mt-1 text-xs text-slate-500">
              {t('aideHeure')}
            </p>
            {erreurDe('heure')}
          </div>
        </div>

        <div>
          <label htmlFor="champ-professionnel" className="block text-sm font-medium">
            {t('champProfessionnel')}
          </label>
          <select
            id="champ-professionnel"
            required
            value={valeurs.professionnel}
            onChange={(e) => modifier('professionnel', e.target.value)}
            aria-invalid={Boolean(erreurs.professionnel)}
            aria-describedby={descripteur('professionnel')}
            className={classeChamp('professionnel')}
          >
            <option value="">{t('choisirProfessionnel')}</option>
            {PROFESSIONNELS.map((p) => (
              <option key={p} value={p}>
                {p}
              </option>
            ))}
          </select>
          {erreurDe('professionnel')}
        </div>

        <div>
          <label htmlFor="champ-motif" className="block text-sm font-medium">
            {t('champMotif')}
          </label>
          <textarea
            id="champ-motif"
            required
            rows={3}
            maxLength={500}
            value={valeurs.motif}
            onChange={(e) => modifier('motif', e.target.value)}
            aria-invalid={Boolean(erreurs.motif)}
            aria-describedby={descripteur('motif')}
            className={classeChamp('motif')}
          />
          {erreurDe('motif')}
        </div>

        <button
          type="submit"
          disabled={envoi}
          className="rounded-lg bg-sky-700 px-4 py-2 font-medium text-white hover:bg-sky-800 disabled:cursor-wait disabled:opacity-60"
        >
          {envoi ? t('envoiEnCours') : t('envoyer')}
        </button>
      </form>
    </section>
  );
}
