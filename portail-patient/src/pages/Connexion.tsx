import { useState, type FormEvent } from 'react';
import { Message } from '../components/Message';
import type { CleTraduction } from '../i18n';
import { useLangue } from '../LangueContext';

// Compte fictif du jeu de démonstration (dossier 1, Julie Tremblay). Aucun secret réel.
export const COMPTE_DEMO = { nomUtilisateur: 'patient.demo', motDePasse: 'Demo123!' } as const;

interface Props {
  message?: CleTraduction;
  onConnecter: (nomUtilisateur: string, motDePasse: string) => Promise<void>;
}

/** Écran de connexion du mode démo : le jeton est émis par l'API (POST /api/auth/jeton). */
export function Connexion({ message, onConnecter }: Props) {
  const { t, basculer } = useLangue();
  const [nomUtilisateur, setNomUtilisateur] = useState('');
  const [motDePasse, setMotDePasse] = useState('');
  const [envoi, setEnvoi] = useState(false);
  const [champsVides, setChampsVides] = useState(false);

  async function soumettre(evenement: FormEvent<HTMLFormElement>) {
    evenement.preventDefault();
    if (!nomUtilisateur.trim() || !motDePasse) {
      setChampsVides(true);
      return;
    }
    setChampsVides(false);
    setEnvoi(true);
    try {
      await onConnecter(nomUtilisateur.trim(), motDePasse);
    } finally {
      setEnvoi(false);
    }
  }

  function utiliserCompteDemo() {
    setNomUtilisateur(COMPTE_DEMO.nomUtilisateur);
    setMotDePasse(COMPTE_DEMO.motDePasse);
    setChampsVides(false);
  }

  const erreur = champsVides ? t('erreurChampsConnexion') : message ? t(message) : undefined;
  const classeChamp = 'mt-1 block w-full rounded-lg border border-slate-300 bg-white px-3 py-2 shadow-sm';

  return (
    <main className="mx-auto mt-16 max-w-md px-4">
      <div className="mb-4 flex justify-end">
        <button
          type="button"
          onClick={basculer}
          className="rounded-lg border border-slate-300 px-3 py-1.5 text-sm hover:bg-slate-100"
        >
          {t('basculerLangue')}
        </button>
      </div>
      <section aria-labelledby="titre-connexion" className="space-y-4 rounded-xl bg-white p-8 shadow-sm ring-1 ring-slate-200">
        <h1 id="titre-connexion" className="text-xl font-bold text-sky-800">
          {t('titreApplication')}
        </h1>
        <p className="text-sm text-slate-600">{t('connexionSousTitre')}</p>

        <Message type="erreur">{erreur}</Message>

        <form noValidate onSubmit={(e) => void soumettre(e)} className="space-y-4">
          <div>
            <label htmlFor="champ-utilisateur" className="block text-sm font-medium">
              {t('champUtilisateur')}
            </label>
            <input
              id="champ-utilisateur"
              autoComplete="username"
              value={nomUtilisateur}
              onChange={(e) => setNomUtilisateur(e.target.value)}
              className={classeChamp}
            />
          </div>
          <div>
            <label htmlFor="champ-mot-de-passe" className="block text-sm font-medium">
              {t('champMotDePasse')}
            </label>
            <input
              id="champ-mot-de-passe"
              type="password"
              autoComplete="current-password"
              value={motDePasse}
              onChange={(e) => setMotDePasse(e.target.value)}
              className={classeChamp}
            />
          </div>
          <button
            type="submit"
            disabled={envoi}
            className="w-full rounded-lg bg-sky-700 px-4 py-2 font-medium text-white hover:bg-sky-800 disabled:cursor-wait disabled:opacity-60"
          >
            {envoi ? t('connexionEnCours') : t('seConnecter')}
          </button>
        </form>

        <div className="rounded-lg border border-dashed border-slate-300 bg-slate-50 p-3 text-sm text-slate-700">
          <p>
            {t('compteDemo')} <code className="font-mono">{COMPTE_DEMO.nomUtilisateur}</code> /{' '}
            <code className="font-mono">{COMPTE_DEMO.motDePasse}</code>
          </p>
          <button type="button" onClick={utiliserCompteDemo} className="mt-2 font-medium text-sky-800 underline">
            {t('utiliserCompteDemo')}
          </button>
        </div>
      </section>
    </main>
  );
}
